package com.retrofit.backend.service;

import com.retrofit.backend.entity.PasswordResetToken;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.PasswordResetTokenRepository;
import com.retrofit.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * "Forgot password", în doi pași:
 *  1. requestReset(email): dacă există cont, generăm un token aleator, salvăm doar amprenta lui (SHA-256)
 *     și trimitem pe email link-ul  <site>/reset-password?token=...
 *  2. resetPassword(token, parolă nouă): verificăm token-ul (există, nefolosit, neexpirat), salvăm parola
 *     criptată cu BCrypt și anulăm toate link-urile userului.
 *
 * Securitate:
 *  - Răspunsul la pasul 1 e mereu același, existe sau nu contul → nimeni nu poate afla ce emailuri sunt înregistrate.
 *  - Token-ul are 256 de biți aleatori (SecureRandom) → imposibil de ghicit.
 *  - Valabil 30 de minute, o singură dată; maxim 3 cereri pe oră pentru același cont (anti-spam).
 */
@Service
public class PasswordResetService {

    private static final int TOKEN_MINUTES = 30;
    private static final int MAX_REQUESTS_PER_HOUR = 3;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final EmailService email;
    private final String frontendUrl;

    public PasswordResetService(UserRepository users, PasswordResetTokenRepository tokens, PasswordEncoder passwordEncoder,
                                EmailService email, @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    @Transactional
    public void requestReset(String rawEmail) {
        String address = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmailIgnoreCase(address).orElse(null);
        if (user == null) return; // nu spunem că nu există contul

        if (tokens.countByUserAndCreatedAtAfter(user, LocalDateTime.now().minusHours(1)) >= MAX_REQUESTS_PER_HOUR) {
            return; // prea multe cereri: tăcem, ca să nu poată fi folosit pentru spam
        }

        String token = newToken();
        PasswordResetToken entry = new PasswordResetToken();
        entry.setUser(user);
        entry.setTokenHash(sha256(token));
        entry.setCreatedAt(LocalDateTime.now());
        entry.setExpiresAt(LocalDateTime.now().plusMinutes(TOKEN_MINUTES));
        tokens.save(entry);

        String link = frontendUrl + "/reset-password?token=" + token;
        email.send(user.getEmail(), user.getUsername(), "Reset your RetroFit password",
                html(user.getUsername(), link), text(user.getUsername(), link));
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72) {
            throw ApiException.badRequest("The password must have between 8 and 72 characters.");
        }
        PasswordResetToken entry = tokens.findByTokenHash(sha256(token == null ? "" : token.trim()))
                .orElseThrow(() -> ApiException.badRequest("This reset link is not valid. Ask for a new one."));
        if (entry.getUsedAt() != null) {
            throw ApiException.badRequest("This reset link was already used. Ask for a new one.");
        }
        if (entry.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.badRequest("This reset link has expired. Ask for a new one.");
        }

        User user = entry.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setHasPassword(true); // și conturile făcute cu Google pot avea acum parolă
        users.save(user);
        tokens.deleteAllForUser(user); // link-ul folosit și celelalte nu mai merg
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String text(String name, String link) {
        return "Hello " + name + ",\n\n"
                + "Someone asked to reset the password of your RetroFit account. Open this link to choose a new one "
                + "(valid for " + TOKEN_MINUTES + " minutes):\n\n" + link + "\n\n"
                + "If it wasn't you, ignore this email — your password stays the same.\n\nRetroFit";
    }

    /** Emailul HTML, în culorile RetroFit (crem, verde închis, auriu). Stiluri inline, ca să arate bine în Gmail/Outlook. */
    private static String html(String name, String link) {
        String safeName = HtmlUtils.htmlEscape(name);
        return """
                <div style="background:#F4EEE4;padding:40px 16px;font-family:Georgia,'Times New Roman',serif;">
                  <div style="max-width:480px;margin:0 auto;background:#FBF8F3;border-radius:20px;padding:36px 32px;border:1px solid #EDE5D8;">
                    <div style="font-size:26px;color:#1B2D1E;font-weight:bold;">RetroFit</div>
                    <div style="font-family:Arial,sans-serif;font-size:10px;letter-spacing:2px;color:#7A6048;margin-top:2px;">SARTORIAL &amp; VINTAGE</div>
                    <h1 style="font-style:italic;font-weight:normal;font-size:28px;color:#1B2D1E;margin:28px 0 12px;">Reset your password</h1>
                    <p style="font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#4A4033;margin:0 0 24px;">
                      Hello %s,<br>someone asked to reset the password of your RetroFit account.
                      Tap the button to choose a new one. The link is valid for %d minutes.
                    </p>
                    <a href="%s" style="display:inline-block;background:#1B2D1E;color:#F4EEE4;text-decoration:none;font-family:Arial,sans-serif;font-size:13px;letter-spacing:2px;padding:15px 28px;border-radius:12px;">CHOOSE A NEW PASSWORD</a>
                    <p style="font-family:Arial,sans-serif;font-size:12.5px;line-height:1.6;color:#968A7A;margin:28px 0 0;">
                      If it wasn't you, ignore this email — your password stays the same.
                    </p>
                  </div>
                </div>
                """.formatted(safeName, TOKEN_MINUTES, link);
    }
}
