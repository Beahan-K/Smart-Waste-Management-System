package com.smartwaste.controller;

import com.smartwaste.dto.Overview;
import com.smartwaste.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Public, non-personal numbers for the home page ("live database statistics"). */
@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final AnalyticsService analytics;

    public PublicController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Overview o = analytics.overview();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("total", o.total());
        body.put("resolved", o.resolved());
        body.put("open", o.open());
        return body;
    }
}
