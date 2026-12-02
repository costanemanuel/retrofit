package com.retrofit.backend.service;

import com.retrofit.backend.dto.AiDtos.ChatRequest;
import com.retrofit.backend.dto.AiDtos.ChatResponse;
import com.retrofit.backend.dto.AiDtos.ImagePayload;
import com.retrofit.backend.dto.AiDtos.MessageResponse;
import com.retrofit.backend.dto.AiDtos.SessionResponse;
import com.retrofit.backend.entity.AiMessage;
import com.retrofit.backend.entity.AiSession;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.AiMessageRepository;
import com.retrofit.backend.repository.AiSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * AI Stylist: construiește promptul (profil, anotimp, garderobă, jurnal de ținute), adaugă istoricul
 * conversației și eventuala poză, cere răspunsul de la Gemini (live, în bucăți) și salvează mesajele.
 */
@Service
public class AiStylistService {

    private static final String NOT_CONFIGURED_REPLY =
            "The AI stylist is not configured yet. Add GEMINI_API_KEY to backend/.env and restart the server.";
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final int MAX_IMAGE_BASE64_CHARS = 7_000_000; // ~5 MB de poză
    private static final String UNAVAILABLE_REPLY =
            "The AI is busy right now (many people are using it). Please try again in a minute — your message was saved.";

    private final GeminiClient gemini;
    private final AiSessionRepository sessions;
    private final AiMessageRepository messages;
    private final UserService userService;
    private final StylistContextBuilder contextBuilder;
    private final String systemTemplate;
    private final int dailyLimit;
    private final int historySize;

    public AiStylistService(GeminiClient gemini, AiSessionRepository sessions, AiMessageRepository messages,
                            UserService userService, StylistContextBuilder contextBuilder,
                            @Value("${ai.daily-message-limit:40}") int dailyLimit,
                            @Value("${ai.history-size:20}") int historySize) throws IOException {
        this.gemini = gemini;
        this.sessions = sessions;
        this.messages = messages;
        this.userService = userService;
        this.contextBuilder = contextBuilder;
        this.dailyLimit = dailyLimit;
        this.historySize = historySize;
        this.systemTemplate = new ClassPathResource("prompts/stylist-system.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ conversații

    @Transactional(readOnly = true)
    public List<SessionResponse> listSessions(Long userId) {
        return sessions.findByUserIdOrderByStartedAtDesc(userId).stream().map(SessionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> listMessages(Long userId, Long sessionId) {
        getOwnedSession(userId, sessionId);
        return messages.findBySessionIdOrderByTimestampAscIdAsc(sessionId).stream().map(MessageResponse::from).toList();
    }

    @Transactional
    public void deleteSession(Long userId, Long sessionId) {
        sessions.delete(getOwnedSession(userId, sessionId));
    }

    @Transactional(readOnly = true)
    public int remainingToday(Long userId) {
        long used = messages.countUserMessagesSince(userId, LocalDate.now().atStartOfDay());
        return (int) Math.max(0, dailyLimit - used);
    }

    // ------------------------------------------------------------------ chat

    /**
     * Trimite mesajul la AI. Fiecare bucată din răspuns e dată live prin onDelta (WebSocket),
     * iar la final întoarcem răspunsul complet, salvat în baza de date.
     * Fără @Transactional intenționat: apelul către Gemini poate dura și nu vrem să ținem
     * o conexiune la baza de date ocupată tot timpul ăsta. Fiecare save are propria tranzacție.
     */
    public ChatResponse chat(Long userId, ChatRequest req, Consumer<String> onDelta) {
        String text = req.message() == null ? "" : req.message().trim();
        GeminiClient.Image image = validateImage(req.image());
        if (text.isEmpty() && image == null) {
            throw ApiException.badRequest("Write a message or attach a photo.");
        }

        int remaining = remainingToday(userId);
        if (remaining <= 0) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "You have reached today's limit of " + dailyLimit + " messages. Come back tomorrow.");
        }

        String titleSource = !text.isEmpty() ? text : "Photo analysis";
        AiSession session = req.sessionId() != null ? getOwnedSession(userId, req.sessionId()) : newSession(userId, titleSource);
        List<GeminiClient.Turn> conversation = recentHistory(session.getId());
        String promptText = !text.isEmpty() ? text : "Please analyse the attached photo in the context of my style and wardrobe.";
        conversation.add(new GeminiClient.Turn("user", promptText, image));

        AiMessage userMessage = save(session, AiMessage.SENDER_USER, text, image != null);

        String reply;
        if (!gemini.isConfigured()) {
            reply = NOT_CONFIGURED_REPLY;
            onDelta.accept(reply);
        } else {
            reply = gemini.generate(buildSystemInstruction(userId) + languageHint(promptText), conversation, onDelta)
                    .map(AiStylistService::cleanReply)
                    .orElseGet(() -> {
                        onDelta.accept(UNAVAILABLE_REPLY);
                        return UNAVAILABLE_REPLY;
                    });
        }
        AiMessage aiMessage = save(session, AiMessage.SENDER_AI, reply, false);

        return new ChatResponse(SessionResponse.from(session), MessageResponse.from(userMessage),
                MessageResponse.from(aiMessage), remaining - 1, req.clientRequestId());
    }

    /** Acceptăm doar poze obișnuite și de maxim ~5 MB. */
    private static GeminiClient.Image validateImage(ImagePayload image) {
        if (image == null || image.data() == null || image.data().isBlank()) return null;
        String mime = image.mimeType() == null ? "" : image.mimeType().toLowerCase();
        if (!ALLOWED_IMAGE_TYPES.contains(mime)) {
            throw ApiException.badRequest("Only JPG, PNG or WEBP photos are supported.");
        }
        String data = image.data().contains(",") ? image.data().substring(image.data().indexOf(',') + 1) : image.data();
        if (data.length() > MAX_IMAGE_BASE64_CHARS) {
            throw ApiException.badRequest("The photo is too large (max 5 MB).");
        }
        return new GeminiClient.Image(mime, data);
    }

    private AiSession newSession(Long userId, String firstMessage) {
        AiSession s = new AiSession();
        s.setUser(userService.getById(userId));
        s.setStartedAt(LocalDateTime.now());
        String title = firstMessage.trim().replaceAll("\\s+", " ");
        s.setTitle(title.length() > 60 ? title.substring(0, 57) + "..." : title);
        return sessions.save(s);
    }

    private AiMessage save(AiSession session, String sender, String content, boolean imageAttached) {
        AiMessage m = new AiMessage();
        m.setSession(session);
        m.setSender(sender);
        m.setContent(content);
        m.setImageAttached(imageAttached);
        m.setTimestamp(LocalDateTime.now());
        return messages.save(m);
    }

    /** Ultimele mesaje din conversație, în ordine cronologică, în formatul cerut de Gemini. */
    private List<GeminiClient.Turn> recentHistory(Long sessionId) {
        List<AiMessage> latest = new ArrayList<>(
                messages.findBySessionIdOrderByTimestampDescIdDesc(sessionId, PageRequest.of(0, historySize)));
        Collections.reverse(latest);

        List<GeminiClient.Turn> turns = new ArrayList<>();
        for (AiMessage m : latest) {
            boolean fromUser = AiMessage.SENDER_USER.equals(m.getSender());
            String content = m.getContent() == null ? "" : m.getContent();
            // Pozele nu se păstrează; îi spunem doar AI-ului că a existat una în mesajul acela
            if (Boolean.TRUE.equals(m.getImageAttached())) {
                content = (content.isBlank() ? "" : content + "\n") + "[I attached a photo to this message.]";
            }
            if (content.isBlank()) continue;
            turns.add(new GeminiClient.Turn(fromUser ? "user" : "model", content));
        }
        // Gemini cere ca prima replică să fie a userului
        while (!turns.isEmpty() && !"user".equals(turns.get(0).role())) turns.remove(0);
        return turns;
    }

    private AiSession getOwnedSession(Long userId, Long sessionId) {
        return sessions.findByIdAndUserId(sessionId, userId).orElseThrow(() -> ApiException.notFound("Conversation"));
    }

    // ------------------------------------------------------------------ prompt

    private static final java.util.Set<String> RO_WORDS = java.util.Set.of("ce", "să", "sa", "și", "si", "cum", "este", "e",
            "pentru", "mâine", "maine", "azi", "port", "vreau", "nu", "îmi", "imi", "mi", "la", "cu", "mă", "ma", "ești",
            "esti", "garderoba", "garderobă", "ținuta", "tinuta", "ținută", "părerea", "parerea", "zici", "crezi");
    private static final java.util.Set<String> EN_WORDS = java.util.Set.of("what", "how", "should", "wear", "the", "my", "is",
            "are", "do", "does", "you", "for", "with", "and", "to", "outfit", "think", "today", "tomorrow", "which", "can",
            "about", "from", "wardrobe", "missing", "i", "me", "it", "this", "that");

    /**
     * Limba ultimului mesaj, ghicită din cuvinte (diacriticele românești contează direct). Datele din garderobă și numele
     * userului pot fi în română, iar modelul tindea să răspundă în română chiar la o întrebare în engleză — de aceea
     * îi spunem explicit, la finalul instrucțiunilor, în ce limbă să răspundă.
     */
    static String languageHint(String text) {
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        int ro = lower.matches("(?s).*[ăâîșşțţ].*") ? 3 : 0, en = 0;
        for (String w : lower.split("[^\\p{L}]+")) {
            if (RO_WORDS.contains(w)) ro++;
            if (EN_WORDS.contains(w)) en++;
        }
        String lang = ro >= 2 && ro > en ? "Romanian" : en >= 2 && en > ro ? "English" : null;
        return lang != null
                ? "\n\nLANGUAGE OF THIS REPLY: the user's latest message is in " + lang + ". Reply ONLY in " + lang
                  + ", even though some wardrobe data or the user's name is in another language."
                : "\n\nLANGUAGE OF THIS REPLY: use the language of the user's latest message, not the language of the wardrobe data.";
    }

    String buildSystemInstruction(Long userId) {
        StylistContextBuilder.Context ctx = contextBuilder.build(userId);
        return systemTemplate
                .replace("{{PROFILE}}", ctx.profile())
                .replace("{{WARDROBE}}", ctx.wardrobe())
                .replace("{{JOURNAL}}", ctx.journal());
    }

    /** Curăță puțin răspunsul: fără rânduri goale în exces. Titlurile și listele Markdown rămân (le afișează frontend-ul). */
    static String cleanReply(String text) {
        return text.replaceAll("\\n{3,}", "\n\n").trim();
    }
}
