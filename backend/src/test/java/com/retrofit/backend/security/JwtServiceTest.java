package com.retrofit.backend.security;

import com.retrofit.backend.entity.Role;
import com.retrofit.backend.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-1234", 7);

    private User user() {
        User u = new User();
        u.setId(42L);
        u.setEmail("ana@example.com");
        u.setRole(new Role(Role.USER));
        return u;
    }

    @Test
    void validTokenIsParsedBack() {
        AuthenticatedUser parsed = jwt.parse(jwt.createToken(user())).orElseThrow();
        assertEquals(42L, parsed.id());
        assertEquals("ana@example.com", parsed.email());
        assertEquals("USER", parsed.role());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.createToken(user());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertTrue(jwt.parse(tampered).isEmpty());
    }

    @Test
    void tokenFromAnotherSecretIsRejected() {
        JwtService other = new JwtService("a-completely-different-secret-0123456789", 7);
        assertTrue(jwt.parse(other.createToken(user())).isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expired = new JwtService("unit-test-secret-unit-test-secret-1234", 0);
        assertTrue(expired.parse(expired.createToken(user())).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        assertTrue(jwt.parse(null).isEmpty());
        assertTrue(jwt.parse("not-a-token").isEmpty());
        assertTrue(jwt.parse("a.b.c").isEmpty());
    }
}
