package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.DecisionSupport;
import com.smartwaste.dto.LabelCount;
import com.smartwaste.dto.Overview;
import com.smartwaste.dto.TrendData;
import com.smartwaste.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** All numbers come from SQL queries on the real database. Nothing here is invented. */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/overview")
    public Overview overview(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return analytics.overview();
    }

    @GetMapping("/categories")
    public List<LabelCount> categories(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return analytics.categories();
    }

    @GetMapping("/areas")
    public List<LabelCount> areas(HttpServletRequest request,
                                  @RequestParam(name = "limit", defaultValue = "10") int limit) {
        AuthContext.requireStaff(request);
        return analytics.areas(Math.min(Math.max(limit, 1), 100));
    }

    @GetMapping("/priorities")
    public List<LabelCount> priorities(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return analytics.priorities();
    }

    @GetMapping("/trends")
    public TrendData trends(HttpServletRequest request, @RequestParam(name = "days", defaultValue = "30") int days) {
        AuthContext.requireStaff(request);
        return analytics.trends(days);
    }

    @GetMapping("/decision-support")
    public DecisionSupport decisionSupport(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return analytics.decisionSupport();
    }
}
