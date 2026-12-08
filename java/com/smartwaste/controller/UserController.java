package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.ProfileUpdateRequest;
import com.smartwaste.dto.ProfileView;
import com.smartwaste.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping("/me")
    public ProfileView profile(HttpServletRequest request) {
        return users.getProfile(AuthContext.requireUser(request).id());
    }

    @PutMapping("/me")
    public ProfileView updateProfile(@Valid @RequestBody ProfileUpdateRequest body, HttpServletRequest request) {
        return users.updateProfile(AuthContext.requireUser(request).id(), body);
    }
}
