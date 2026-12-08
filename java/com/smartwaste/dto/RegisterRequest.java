package com.smartwaste.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your full name.")
        @Size(min = 2, max = 100, message = "Name must be 2 to 100 characters.")
        String name,

        @NotBlank(message = "Enter your email address.")
        @Email(message = "Invalid email address.")
        @Size(max = 150, message = "Email is too long.")
        String email,

        @NotBlank(message = "Enter your mobile number.")
        @Pattern(regexp = "^[6-9][0-9]{9}$", message = "Enter a valid 10-digit mobile number.")
        String phone,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).*$", message = "Password must include letters and numbers.")
        String password,

        @NotBlank(message = "Confirm your password.")
        String confirmPassword,

        @NotBlank(message = "Enter your address.")
        @Size(max = 255, message = "Address is too long.")
        String address,

        @NotBlank(message = "Enter your area or locality.")
        @Size(max = 100, message = "Area is too long.")
        String area) {
}
