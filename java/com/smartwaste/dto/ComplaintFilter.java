package com.smartwaste.dto;

/** Search / filter / sort / page options for complaint lists. Any field may be null or blank. */
public record ComplaintFilter(Long userId, String search, String status, String priority, String category,
                              String area, String sort, String order, int page, int size) {
}
