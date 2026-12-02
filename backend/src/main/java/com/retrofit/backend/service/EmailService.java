package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Trimite emailuri prin Brevo (serviciu de email, gratuit până la 300 de emailuri pe zi).
 *
 * De ce prin API (HTTPS) și nu prin SMTP? Render, pe planul gratuit, blochează porturile SMTP (25, 465, 587),
 * deci serverul nu poate trimite emailuri "clasic". O cerere HTTPS către api.brevo.com merge oriunde.
 *
 * Dacă BREVO_API_KEY nu e setat (de exemplu când rulezi local), emailul nu se trimite:
 * conținutul și link-ul apar în consola backend-ului, ca să poți testa fără cont de email.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;
    private final String fromEmail;
    private final String fromName;

    public EmailService(RestTemplate restTemplate,
                        @Value("${brevo.api-key:}") String apiKey,
                        @Value("${mail.from-email:}") String fromEmail,
                        @Value("${mail.from-name:RetroFit}") String fromName) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.fromEmail = fromEmail == null ? "" : fromEmail.trim();
        this.fromName = fromName;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !fromEmail.isEmpty();
    }

    /** Trimite un email. Întoarce false dacă n-a putut (problema e scrisă în log, userul nu o vede). */
    public boolean send(String toEmail, String toName, String subject, String html, String text) {
        if (!isConfigured()) {
            log.warn("Email not configured (BREVO_API_KEY / MAIL_FROM_EMAIL). Would send to {}:\n{}\n{}", toEmail, subject, text);
            return false;
        }
        ObjectNode body = mapper.createObjectNode();
        body.putObject("sender").put("email", fromEmail).put("name", fromName);
        body.putArray("to").addObject().put("email", toEmail).put("name", toName == null ? toEmail : toName);
        body.put("subject", subject);
        body.put("htmlContent", html);
        body.put("textContent", text);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", apiKey);
        try {
            restTemplate.postForEntity(BREVO_URL, new HttpEntity<>(body.toString(), headers), String.class);
            log.info("Email '{}' sent to {}", subject, toEmail);
            return true;
        } catch (Exception e) {
            log.error("Could not send email to {}: {}", toEmail, e.getMessage());
            return false;
        }
    }
}
