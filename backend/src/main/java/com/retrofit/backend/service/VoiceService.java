package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.retrofit.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mesaje vocale: înregistrarea (WAV, făcută în browser / aplicație) → Gemini o transcrie, în limba în care ai vorbit.
 * Gemini înțelege direct audio (model multimodal) și recunoaște singur limba, deci nu alegi tu nimic.
 * Textul transcris ajunge în căsuța de chat, iar AI Stylist răspunde în aceeași limbă.
 */
@Service
public class VoiceService {

    public record Transcript(String text, String language) {}

    private static final int DAILY_LIMIT = 60;
    private static final int MAX_BASE64 = 4_000_000; // ~90 de secunde de WAV la 16 kHz

    private final GeminiClient gemini;
    private final Map<Long, int[]> usage = new ConcurrentHashMap<>();
    private final Map<Long, LocalDate> usageDay = new ConcurrentHashMap<>();

    public VoiceService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public Transcript transcribe(Long userId, String base64, String mimeType) {
        if (!gemini.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is not configured on the server.");
        }
        if (base64 == null || base64.isBlank()) throw ApiException.badRequest("No recording received.");
        if (base64.length() > MAX_BASE64) throw ApiException.badRequest("The recording is too long. Keep it under a minute.");
        count(userId);

        String mime = mimeType == null || mimeType.isBlank() ? "audio/wav" : mimeType;
        String clean = base64.contains(",") ? base64.substring(base64.indexOf(',') + 1) : base64;
        JsonNode json = gemini.generateJson(PROMPT, new GeminiClient.Image(mime, clean))
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is busy right now. Try again in a minute."));

        String text = json.path("text").asText("").trim();
        if (text.isEmpty()) throw ApiException.badRequest("I couldn't hear anything. Try again, a bit closer to the microphone.");
        if (text.length() > 4000) text = text.substring(0, 4000);
        return new Transcript(text, json.path("language").asText("").trim());
    }

    private void count(Long userId) {
        LocalDate today = LocalDate.now();
        if (!today.equals(usageDay.get(userId))) {
            usageDay.put(userId, today);
            usage.put(userId, new int[]{0});
        }
        int[] c = usage.computeIfAbsent(userId, k -> new int[]{0});
        synchronized (c) {
            if (c[0] >= DAILY_LIMIT) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "You have used today's " + DAILY_LIMIT + " voice messages. Come back tomorrow.");
            }
            c[0]++;
        }
    }

    private static final String PROMPT = """
            Transcribe this voice message exactly as spoken, in the ORIGINAL language (do not translate).
            Add normal punctuation and capital letters; use correct diacritics (e.g. Romanian ă â î ș ț).
            Leave out filler sounds like "umm". If nothing intelligible is said, return an empty text.
            Answer ONLY with JSON: {"text": "...", "language": "BCP-47 code of the spoken language, e.g. ro-RO, en-US, de-DE"}
            """;
}
