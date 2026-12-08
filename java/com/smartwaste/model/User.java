package com.smartwaste.model;

import java.time.LocalDateTime;

/** A citizen account. Mirrors the `users` table. Never send this record to the browser (it holds the password hash). */
public record User(long id, String name, String email, String phone, String passwordHash,
                   String address, String area, LocalDateTime createdAt) {
}
