package com.retrofit.backend.service;

import com.retrofit.backend.dto.AuthDtos.ChangePasswordRequest;
import com.retrofit.backend.dto.AuthDtos.OnboardingRequest;
import com.retrofit.backend.dto.AuthDtos.UpdateProfileRequest;
import com.retrofit.backend.dto.AuthDtos.UserResponse;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository users;
    private final OutfitLogRepository outfits;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, OutfitLogRepository outfits, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.outfits = outfits;
        this.passwordEncoder = passwordEncoder;
    }

    public User getById(Long id) {
        // Token valid, dar contul a fost șters între timp
        return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Your session has expired. Please log in again."));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long id) {
        return UserResponse.from(getById(id));
    }

    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest req) {
        User user = getById(id);
        user.setUsername(req.username().trim());
        return UserResponse.from(users.save(user));
    }

    /** Salvează alegerile din onboarding. Câmpurile lipsă (null) rămân cum erau. */
    @Transactional
    public UserResponse saveOnboarding(Long id, OnboardingRequest req) {
        User user = getById(id);
        if (req.preferredStyle() != null) {
            String style = req.preferredStyle().trim();
            user.setPreferredStyle(style.isEmpty() ? null : style);
        }
        if (req.usualOccasions() != null) {
            String joined = String.join(", ", req.usualOccasions().stream()
                    .map(o -> o.replace(",", " ").trim()).filter(o -> !o.isEmpty()).distinct().toList());
            user.setUsualOccasions(joined.isEmpty() ? null : (joined.length() > 400 ? joined.substring(0, 400) : joined));
        }
        if (Boolean.TRUE.equals(req.completed())) user.setOnboardingCompleted(true);
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest req) {
        User user = getById(id);
        // Conturile create cu Google nu au o parolă veche de verificat: aici își aleg prima parolă
        if (user.canUsePassword() && (req.currentPassword() == null
                || !passwordEncoder.matches(req.currentPassword(), user.getPassword()))) {
            throw ApiException.badRequest("Your current password is not correct.");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setHasPassword(true);
        users.save(user);
    }

    /** Șterge contul cu tot ce ține de el: ținute, piese, conversații AI. */
    @Transactional
    public void deleteAccount(Long id, String password) {
        User user = getById(id);
        if (user.canUsePassword() && (password == null || !passwordEncoder.matches(password, user.getPassword()))) {
            throw ApiException.badRequest("The password is not correct.");
        }
        // Ținutele referă piesele, deci le ștergem primele; piesele și conversațiile se șterg în cascadă cu userul.
        outfits.deleteAll(outfits.findByUserId(id));
        users.delete(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAll() {
        return users.findAll().stream().map(UserResponse::from).toList();
    }
}
