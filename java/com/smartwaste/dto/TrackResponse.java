package com.smartwaste.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Result of the tracking page. Anyone with a complaint ID sees the limited fields.
 * The full detail is included only for the complaint's owner or staff (fullAccess = true).
 */
public record TrackResponse(String complaintCode, String category, String area, String priority, String status,
                            String assignedOfficer, LocalDateTime createdAt, LocalDateTime updatedAt,
                            List<StatusEntry> timeline, boolean fullAccess, ComplaintDetail detail) {
}
