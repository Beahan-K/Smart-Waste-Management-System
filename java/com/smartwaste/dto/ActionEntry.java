package com.smartwaste.dto;

import java.time.LocalDateTime;

public record ActionEntry(String adminName, String action, String description, LocalDateTime createdAt) {
}
