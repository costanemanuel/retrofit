package com.retrofit.backend.security;

import java.security.Principal;

/**
 * Utilizatorul logat, extras din token. Îl primești în controller cu
 * {@code @AuthenticationPrincipal AuthenticatedUser me}.
 * getName() întoarce id-ul ca text; WebSocket-ul îl folosește ca destinatar.
 */
public record AuthenticatedUser(Long id, String email, String role) implements Principal {

    @Override
    public String getName() {
        return String.valueOf(id);
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
