package com.retrofit.backend.controller;

import com.retrofit.backend.dto.AuthDtos.UserResponse;
import com.retrofit.backend.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Doar pentru ADMIN (vezi SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return userService.listAll();
    }
}
