package com.smartwaste.dto;

import java.time.LocalDateTime;

public record StatusEntry(String oldStatus, String newStatus, String changedBy, String remarks,
                          LocalDateTime createdAt) {
}
