package com.smartwaste.dto;

import java.util.Map;

/** avgResolutionHours is null until at least one complaint has been resolved. */
public record Overview(long total, Map<String, Long> byStatus, long open, long resolved, long criticalOpen,
                       Double avgResolutionHours) {
}
