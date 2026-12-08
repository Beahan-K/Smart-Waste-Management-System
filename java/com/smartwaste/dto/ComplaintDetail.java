package com.smartwaste.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Everything about one complaint, including the AI analysis and status history. */
public record ComplaintDetail(long id, String complaintCode, long userId, String userName, String userPhone,
                              String title, String description, String category, String location, String area,
                              LocalDate incidentDate, String additionalDetails, String imageUrl,
                              String priority, String status, Long assignedAdminId, String assignedOfficer,
                              String resolutionNotes, LocalDateTime createdAt, LocalDateTime updatedAt,
                              LocalDateTime resolvedAt, AiAnalysis analysis, List<StatusEntry> history) {

    public ComplaintDetail withExtras(AiAnalysis newAnalysis, List<StatusEntry> newHistory) {
        return new ComplaintDetail(id, complaintCode, userId, userName, userPhone, title, description, category,
                location, area, incidentDate, additionalDetails, imageUrl, priority, status, assignedAdminId,
                assignedOfficer, resolutionNotes, createdAt, updatedAt, resolvedAt, newAnalysis, newHistory);
    }
}
