package com.retrofit.backend.dto;

import com.retrofit.backend.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** Obiectele care circulă între frontend și backend pentru conturi. */
public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Choose a display name.")
            @Size(min = 2, max = 40, message = "The name must have between 2 and 40 characters.")
            String username,

            @NotBlank(message = "Enter your email.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 120, message = "The email is too long.")
            String email,

            @NotBlank(message = "Choose a password.")
            @Size(min = 8, max = 72, message = "The password must have at least 8 characters.")
            String password
    ) {}

    /** Forgot password, pasul 1: emailul contului. */
    public record ForgotPasswordRequest(
            @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email address.") String email
    ) {}

    /** Forgot password, pasul 2: token-ul din link + parola nouă. */
    public record ResetPasswordRequest(
            @NotBlank(message = "The reset link is missing.") String token,
            @NotBlank(message = "Choose a password.")
            @Size(min = 8, max = 72, message = "The password must have at least 8 characters.")
            String newPassword
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Enter your email.") String email,
            @NotBlank(message = "Enter your password.") String password
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Choose a display name.")
            @Size(min = 2, max = 40, message = "The name must have between 2 and 40 characters.")
            String username
    ) {}

    /** currentPassword lipsește doar la conturile create cu Google care își setează prima parolă. */
    public record ChangePasswordRequest(
            String currentPassword,

            @NotBlank(message = "Choose a new password.")
            @Size(min = 8, max = 72, message = "The new password must have at least 8 characters.")
            String newPassword
    ) {}

    /** password e cerută doar dacă contul are parolă (conturile doar-Google confirmă din interfață). */
    public record DeleteAccountRequest(String password) {}

    /** "credential" = ID token-ul primit de frontend de la butonul Google. */
    public record GoogleLoginRequest(
            @NotBlank(message = "Missing Google credential.") String credential
    ) {}

    public record UserResponse(Long id, String username, String email, String role, LocalDateTime createdAt,
                               boolean hasPassword, boolean googleLinked,
                               boolean onboardingCompleted, String preferredStyle, List<String> usualOccasions) {
        public static UserResponse from(User user) {
            List<String> occasions = user.getUsualOccasions() == null || user.getUsualOccasions().isBlank()
                    ? List.of()
                    : Arrays.stream(user.getUsualOccasions().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            return new UserResponse(user.getId(), user.getUsername(), user.getEmail(),
                    user.getRoleName(), user.getCreatedAt(), user.canUsePassword(), user.getGoogleId() != null,
                    user.hasCompletedOnboarding(), user.getPreferredStyle(), occasions);
        }
    }

    /**
     * Onboarding: stilul și ocaziile alese (pot lipsi dacă userul sare pasul) + dacă ghidul s-a terminat.
     * Folosit și mai târziu, din pagina Account, ca userul să-și schimbe preferințele.
     */
    public record OnboardingRequest(
            @Size(max = 60, message = "The style name is too long.") String preferredStyle,
            List<@Size(max = 60) String> usualOccasions,
            Boolean completed
    ) {}

    public record AuthResponse(String token, UserResponse user) {}
}
