package com.smartwaste.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
        @NotBlank(message = "Enter your email address.") String email,

        @NotBlank(message = "Enter your registered mobile number.") String phone,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).*$", message = "Password must include letters and numbers.")
        String newPassword,

        @NotBlank(message = "Confirm your password.") String confirmPassword) {
}
