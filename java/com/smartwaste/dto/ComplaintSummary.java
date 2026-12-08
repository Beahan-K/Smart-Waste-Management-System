package com.smartwaste.dto;

import java.time.LocalDateTime;

/** One row in a complaint list. */
public record ComplaintSummary(long id, String complaintCode, String title, String category, String area,
                               String location, String priority, String status, String userName,
                               String assignedOfficer, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
