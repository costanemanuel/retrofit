package com.retrofit.backend.controller;

import com.retrofit.backend.dto.AuthDtos.ChangePasswordRequest;
import com.retrofit.backend.dto.AuthDtos.DeleteAccountRequest;
import com.retrofit.backend.dto.AuthDtos.OnboardingRequest;
import com.retrofit.backend.dto.AuthDtos.UpdateProfileRequest;
import com.retrofit.backend.dto.AuthDtos.UserResponse;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Contul userului logat ("me"). */
@RestController
@RequestMapping("/api/users/me")
public class AccountController {

    private final UserService userService;

    public AccountController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser me) {
        return userService.me(me.id());
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal AuthenticatedUser me,
                               @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(me.id(), request);
    }

    /** Onboarding: stilul, ocaziile și "am terminat ghidul". */
    @PutMapping("/onboarding")
    public UserResponse onboarding(@AuthenticationPrincipal AuthenticatedUser me,
                                   @Valid @RequestBody OnboardingRequest request) {
        return userService.saveOnboarding(me.id(), request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthenticatedUser me,
                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(me.id(), request);
    }

    /** POST în loc de DELETE pentru că trimitem parola în body, ca confirmare. */
    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me,
                       @RequestBody DeleteAccountRequest request) {
        userService.deleteAccount(me.id(), request.password());
    }
}
