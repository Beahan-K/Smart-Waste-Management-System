package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.ForgotPasswordRequest;
import com.smartwaste.dto.LoginRequest;
import com.smartwaste.dto.RegisterRequest;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
        auth.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Account created. You can log in now."));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        SessionUser user = auth.loginUser(body.email(), body.password());
        AuthContext.login(request, user);
        return Map.of("name", user.name(), "role", user.role(), "redirect", "/dashboard");
    }

    @PostMapping("/admin/login")
    public Map<String, Object> adminLogin(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        SessionUser user = auth.loginAdmin(body.email(), body.password());
        AuthContext.login(request, user);
        return Map.of("name", user.name(), "role", user.role(), "redirect", "/admin/dashboard");
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        AuthContext.logout(request);
        return Map.of("message", "You have been logged out.");
    }

    /** Lets every page ask "who is logged in?". Answers {"authenticated": false} for visitors. */
    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        SessionUser user = AuthContext.get(request);
        Map<String, Object> body = new LinkedHashMap<>();
        if (user == null) {
            body.put("authenticated", false);
            return body;
        }
        body.put("authenticated", true);
        body.put("id", user.id());
        body.put("name", user.name());
        body.put("role", user.role());
        body.put("staffRole", user.staffRole());
        return body;
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        auth.resetPassword(request);
        return Map.of("message", "Your password has been changed. You can log in now.");
    }
}
