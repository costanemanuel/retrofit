package com.retrofit.backend.controller;

import com.retrofit.backend.dto.AuthDtos.AuthResponse;
import com.retrofit.backend.dto.AuthDtos.ForgotPasswordRequest;
import com.retrofit.backend.dto.AuthDtos.ResetPasswordRequest;
import com.retrofit.backend.service.PasswordResetService;
import java.util.Map;
import com.retrofit.backend.dto.AuthDtos.GoogleLoginRequest;
import com.retrofit.backend.dto.AuthDtos.LoginRequest;
import com.retrofit.backend.dto.AuthDtos.RegisterRequest;
import com.retrofit.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    /** Forgot password, pasul 1. Răspunsul e mereu același, ca să nu se poată afla ce emailuri au cont. */
    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.email());
        return Map.of("message", "If an account exists for this email, we sent a link to reset the password.");
    }

    /** Forgot password, pasul 2: link-ul din email + parola nouă. */
    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return Map.of("message", "Your password was changed. You can sign in now.");
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Login / înregistrare cu Google: primește token-ul de la butonul Google și întoarce token-ul nostru. */
    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest request) {
        return authService.loginWithGoogle(request.credential());
    }
}
