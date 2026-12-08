package com.smartwaste.dto;

import java.util.List;

/** pending = Submitted; underReview; inProgress = Assigned + In Progress; criticalOpen = Critical and not closed. */
public record Dashboard(long total, long pending, long underReview, long inProgress, long resolved, long rejected,
                        long criticalOpen, List<ComplaintSummary> recent, List<LabelCount> trend,
                        List<LabelCount> categories, List<LabelCount> areas, List<LabelCount> priorities) {
}
