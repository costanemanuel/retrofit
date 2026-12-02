package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrofit.backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Set;

/**
 * Verifică token-ul primit de la Google. Acceptă ID token (butonul oficial)
 * și access token (butonul nostru). Întrebăm Google dacă e valid și emis pentru aplicația noastră.
 */
@Component
public class GoogleTokenVerifier {

    private static final String ID_TOKEN_INFO = "https://oauth2.googleapis.com/tokeninfo?id_token={token}";
    private static final String ACCESS_TOKEN_INFO = "https://oauth2.googleapis.com/tokeninfo?access_token={token}";
    private static final String USER_INFO = "https://www.googleapis.com/oauth2/v3/userinfo";
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    public record GoogleUser(String sub, String email, String name) {}

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String clientId;

    public GoogleTokenVerifier(RestTemplate restTemplate, @Value("${google.client-id:}") String clientId) {
        this.restTemplate = restTemplate;
        this.clientId = clientId == null ? "" : clientId.trim();
    }

    public GoogleUser verify(String token) {
        if (clientId.isEmpty()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is not configured on the server.");
        }
        if (token == null || token.isBlank()) throw invalid();
        boolean isIdToken = token.startsWith("eyJ") && token.split("\\.").length == 3;
        return isIdToken ? verifyIdToken(token) : verifyAccessToken(token);
    }

    private GoogleUser verifyIdToken(String idToken) {
        JsonNode info = fetch(ID_TOKEN_INFO, idToken);
        boolean audienceOk = clientId.equals(info.path("aud").asText());
        boolean issuerOk = ISSUERS.contains(info.path("iss").asText());
        boolean notExpired = info.path("exp").asLong(0) > Instant.now().getEpochSecond();
        if (!audienceOk || !issuerOk || !notExpired) throw invalid();
        return toUser(info.path("sub").asText(""), info.path("email").asText(""),
                info.path("email_verified").asText(), info.path("name").asText(null));
    }

    private GoogleUser verifyAccessToken(String accessToken) {
        JsonNode info = fetch(ACCESS_TOKEN_INFO, accessToken);
        boolean audienceOk = clientId.equals(info.path("aud").asText()) || clientId.equals(info.path("azp").asText());
        boolean notExpired = info.path("expires_in").asLong(0) > 0;
        if (!audienceOk || !notExpired) throw invalid();

        JsonNode profile;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            String body = restTemplate.exchange(USER_INFO, HttpMethod.GET, new HttpEntity<>(headers), String.class).getBody();
            profile = mapper.readTree(body);
        } catch (Exception e) {
            throw invalid();
        }

        String sub = profile.path("sub").asText("");
        if (!sub.equals(info.path("sub").asText())) throw invalid();
        return toUser(sub, profile.path("email").asText(""),
                profile.path("email_verified").asText(), profile.path("name").asText(null));
    }

    private JsonNode fetch(String url, String token) {
        try {
            return mapper.readTree(restTemplate.getForObject(url, String.class, token));
        } catch (Exception e) {
            throw invalid();
        }
    }

    private GoogleUser toUser(String sub, String email, String emailVerified, String name) {
        if (sub.isEmpty() || email.isEmpty()) throw invalid();
        if (!"true".equals(emailVerified)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Your Google email address is not verified.");
        }
        return new GoogleUser(sub, email, name);
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in failed. Please try again.");
    }
}