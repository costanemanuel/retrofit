package com.retrofit.backend.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Autentifică conexiunea WebSocket: la CONNECT, frontend-ul trimite header-ul
 * "Authorization: Bearer <token>". Fără token valid conexiunea e refuzată.
 * După asta, mesajele trimise cu convertAndSendToUser(id, ...) ajung doar la userul respectiv.
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;

    public StompAuthChannelInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String header = accessor.getFirstNativeHeader("Authorization");
            String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7).trim() : null;
            AuthenticatedUser user = jwtService.parse(token)
                    .orElseThrow(() -> new MessagingException("Invalid or missing token"));
            accessor.setUser(user);
        }
        return message;
    }
}
