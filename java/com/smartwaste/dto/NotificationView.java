package com.smartwaste.dto;

import java.time.LocalDateTime;

public record NotificationView(long id, Long complaintId, String message, boolean read, LocalDateTime createdAt) {
}
