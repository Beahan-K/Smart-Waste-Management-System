package com.smartwaste.dto;

import java.util.List;

public record AdminComplaintView(ComplaintDetail complaint, List<ActionEntry> actions) {
}
