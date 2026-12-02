package com.retrofit.backend.service;

import com.retrofit.backend.dto.AuthDtos.AuthResponse;
import com.retrofit.backend.dto.AuthDtos.LoginRequest;
import com.retrofit.backend.dto.AuthDtos.RegisterRequest;
import com.retrofit.backend.dto.AuthDtos.UserResponse;
import com.retrofit.backend.entity.Role;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.RoleRepository;
import com.retrofit.backend.repository.UserRepository;
import com.retrofit.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final GoogleTokenVerifier googleVerifier;
    private final String adminEmail;

    public AuthService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                       JwtService jwtService, GoogleTokenVerifier googleVerifier,
                       @Value("${app.admin-email:}") String adminEmail) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.googleVerifier = googleVerifier;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        User user = new User();
        user.setUsername(req.username().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setHasPassword(true);
        user.setRole(roleFor(email));
        user.setCreatedAt(LocalDateTime.now());
        user.setOnboardingCompleted(false); // cont nou → vede ghidul de bun venit
        users.save(user);

        return new AuthResponse(jwtService.createToken(user), UserResponse.from(user));
    }

    /**
     * Login cu Google. Dacă emailul are deja cont, îl legăm de Google și îl logăm;
     * dacă nu, creăm contul automat (fără parolă; și-o poate seta mai târziu din pagina Account).
     */
    @Transactional
    public AuthResponse loginWithGoogle(String credential) {
        GoogleTokenVerifier.GoogleUser google = googleVerifier.verify(credential);
        String email = normalizeEmail(google.email());

        User user = users.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setUsername(displayNameFrom(google.name(), email));
            u.setPassword(passwordEncoder.encode(randomSecret())); // nimeni nu o știe, deci nu se poate folosi
            u.setHasPassword(false);
            u.setRole(roleFor(email));
            u.setCreatedAt(LocalDateTime.now());
            u.setOnboardingCompleted(false);
            return u;
        });
        if (user.getGoogleId() == null) user.setGoogleId(google.sub());
        users.save(user);

        return new AuthResponse(jwtService.createToken(user), UserResponse.from(user));
    }

    private Role roleFor(String email) {
        String roleName = (!adminEmail.isEmpty() && adminEmail.equals(email)) ? Role.ADMIN : Role.USER;
        return roles.findByName(roleName).orElseGet(() -> roles.save(new Role(roleName)));
    }

    private static String displayNameFrom(String name, String email) {
        String n = (name != null && !name.isBlank()) ? name.trim() : email.substring(0, email.indexOf('@'));
        return n.length() > 40 ? n.substring(0, 40) : n;
    }

    private static String randomSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(normalizeEmail(req.email()))
                .filter(User::canUsePassword)
                .filter(u -> u.getPassword() != null && passwordEncoder.matches(req.password(), u.getPassword()))
                // Același mesaj pentru email greșit și parolă greșită, ca să nu ghicească nimeni ce conturi există
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password."));
        return new AuthResponse(jwtService.createToken(user), UserResponse.from(user));
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
