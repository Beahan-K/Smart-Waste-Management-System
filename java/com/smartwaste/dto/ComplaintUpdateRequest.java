package com.smartwaste.dto;

public record ComplaintUpdateRequest(String title, String description, String location, String area,
                                     String additionalDetails) {
}
