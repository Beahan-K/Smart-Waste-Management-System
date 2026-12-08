package com.smartwaste.dto;

import java.util.List;

public record TrendData(List<LabelCount> daily, List<LabelCount> monthly) {
}
