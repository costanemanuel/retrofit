package com.retrofit.backend.controller;

import com.retrofit.backend.dto.AiDtos.ChatRequest;
import com.retrofit.backend.dto.AiDtos.ChatResponse;
import com.retrofit.backend.dto.AiDtos.MessageResponse;
import com.retrofit.backend.dto.AiDtos.SessionResponse;
import com.retrofit.backend.dto.AiDtos.StreamChunk;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.AiStylistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiStylistController {

    private final AiStylistService aiStylistService;
    private final SimpMessagingTemplate messagingTemplate;

    public AiStylistController(AiStylistService aiStylistService, SimpMessagingTemplate messagingTemplate) {
        this.aiStylistService = aiStylistService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/sessions")
    public List<SessionResponse> sessions(@AuthenticationPrincipal AuthenticatedUser me) {
        return aiStylistService.listSessions(me.id());
    }

    @GetMapping("/sessions/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return aiStylistService.listMessages(me.id(), id);
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        aiStylistService.deleteSession(me.id(), id);
    }

    @GetMapping("/quota")
    public Map<String, Integer> quota(@AuthenticationPrincipal AuthenticatedUser me) {
        return Map.of("remainingToday", aiStylistService.remainingToday(me.id()));
    }

    /**
     * Trimite un mesaj (text și/sau poză). Cât timp AI-ul scrie, fiecare bucată de text e trimisă live
     * prin WebSocket pe "/user/queue/stylist-stream". La final, răspunsul complet vine în body-ul HTTP
     * și pe "/user/queue/stylist", la toate dispozitivele logate ale aceluiași user.
     */
    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody ChatRequest request) {
        String requestId = request.clientRequestId();
        ChatResponse response = aiStylistService.chat(me.id(), request, delta ->
                messagingTemplate.convertAndSendToUser(me.getName(), "/queue/stylist-stream", new StreamChunk(requestId, delta)));
        messagingTemplate.convertAndSendToUser(me.getName(), "/queue/stylist", response);
        return response;
    }
}
