package com.smartwaste.dto;

import java.util.List;

public record DecisionSupport(long total, List<LabelCount> topAreas, LabelCount topCategory,
                              List<ComplaintSummary> needAttention, List<RepeatedArea> repeatedAreas,
                              List<ComplaintSummary> oldestUnresolved, List<RisingCategory> risingCategories) {
}
