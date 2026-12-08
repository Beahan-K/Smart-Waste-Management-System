package com.smartwaste.model;

import java.time.LocalDateTime;

/** A staff account (role ADMIN or OFFICER). Mirrors the `admins` table. */
public record Admin(long id, String name, String email, String passwordHash, String role, LocalDateTime createdAt) {
}
