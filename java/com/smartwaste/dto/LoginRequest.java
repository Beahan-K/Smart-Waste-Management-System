package com.smartwaste.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Enter your email address.") String email,
        @NotBlank(message = "Password is required.") String password) {
}
