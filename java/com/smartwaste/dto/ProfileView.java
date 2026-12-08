package com.smartwaste.dto;

import java.time.LocalDateTime;

public record ProfileView(long id, String name, String email, String phone, String address, String area,
                          LocalDateTime createdAt) {
}
