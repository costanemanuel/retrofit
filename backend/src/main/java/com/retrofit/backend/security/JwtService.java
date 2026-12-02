package com.retrofit.backend.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.retrofit.backend.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Creează și verifică token-uri JWT semnate cu HMAC-SHA256 (algoritmul "HS256").
 * Un token are trei părți: header.payload.semnătură, fiecare în Base64URL.
 * Payload-ul conține id-ul userului (sub), emailul, rolul și data expirării (exp).
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private final ObjectMapper mapper = new ObjectMapper();
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder decoder = Base64.getUrlDecoder();
    private final byte[] secret;
    private final Duration validity;

    public JwtService(@Value("${app.jwt.secret:}") String configuredSecret,
                      @Value("${app.jwt.expiration-days:7}") long expirationDays) {
        this.secret = resolveSecret(configuredSecret);
        this.validity = Duration.ofDays(expirationDays);
    }

    private static byte[] resolveSecret(String configured) {
        if (configured != null && configured.getBytes(StandardCharsets.UTF_8).length >= 32) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        log.warn("JWT_SECRET is missing or shorter than 32 characters. Using a random secret: "
                + "everyone will be logged out when the server restarts. Set JWT_SECRET in backend/.env.");
        byte[] random = new byte[48];
        new SecureRandom().nextBytes(random);
        return random;
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        ObjectNode payload = mapper.createObjectNode();
        payload.put("sub", String.valueOf(user.getId()));
        payload.put("email", user.getEmail());
        payload.put("role", user.getRoleName());
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", now.plus(validity).getEpochSecond());

        String header = encode(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String body = encode(payload.toString().getBytes(StandardCharsets.UTF_8));
        String unsigned = header + "." + body;
        return unsigned + "." + encode(sign(unsigned));
    }

    /** Întoarce userul din token dacă semnătura e validă și token-ul nu a expirat. */
    public Optional<AuthenticatedUser> parse(String token) {
        if (token == null) return Optional.empty();
        String[] parts = token.split("\\.");
        if (parts.length != 3) return Optional.empty();

        try {
            byte[] expected = sign(parts[0] + "." + parts[1]);
            byte[] actual = decoder.decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) return Optional.empty();

            JsonNode payload = mapper.readTree(decoder.decode(parts[1]));
            long exp = payload.path("exp").asLong(0);
            if (exp <= Instant.now().getEpochSecond()) return Optional.empty();

            Long id = Long.valueOf(payload.path("sub").asText());
            return Optional.of(new AuthenticatedUser(id, payload.path("email").asText(), payload.path("role").asText("USER")));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign JWT", e);
        }
    }

    private String encode(byte[] bytes) {
        return encoder.encodeToString(bytes);
    }
}
