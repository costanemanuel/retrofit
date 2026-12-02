package com.retrofit.backend.dto;

import com.retrofit.backend.entity.AiMessage;
import com.retrofit.backend.entity.AiSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AiDtos {

    private AiDtos() {}

    /** O poză atașată la mesaj, trimisă ca text Base64 (fără prefixul "data:image/...;base64,"). */
    public record ImagePayload(String mimeType, String data) {}

    /**
     * Mesaj nou către AI. sessionId lipsește la primul mesaj (se creează o conversație nouă).
     * Trebuie să existe text, poză sau amândouă. clientRequestId leagă bucățile trimise live prin WebSocket
     * de mesajul care le-a cerut.
     */
    public record ChatRequest(
            Long sessionId,
            @Size(max = 4000, message = "The message is too long (max 4000 characters).") String message,
            @Valid ImagePayload image,
            @Size(max = 64) String clientRequestId
    ) {}

    public record MessageResponse(Long id, String sender, String content, LocalDateTime timestamp, boolean imageAttached) {
        public static MessageResponse from(AiMessage m) {
            return new MessageResponse(m.getId(), m.getSender(), m.getContent(), m.getTimestamp(),
                    Boolean.TRUE.equals(m.getImageAttached()));
        }
    }

    public record SessionResponse(Long id, String title, LocalDateTime startedAt) {
        public static SessionResponse from(AiSession s) {
            return new SessionResponse(s.getId(), s.getTitle(), s.getStartedAt());
        }
    }

    /** Răspunsul complet la un mesaj: conversația, mesajul tău salvat și răspunsul AI-ului. */
    public record ChatResponse(SessionResponse session, MessageResponse userMessage, MessageResponse reply,
                               int remainingToday, String clientRequestId) {}

    /** O bucată de text din răspuns, trimisă live prin WebSocket cât timp AI-ul scrie. */
    public record StreamChunk(String clientRequestId, String delta) {}
}
