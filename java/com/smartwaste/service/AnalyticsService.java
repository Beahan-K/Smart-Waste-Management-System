package com.smartwaste.service;

import com.smartwaste.dto.Dashboard;
import com.smartwaste.dto.DecisionSupport;
import com.smartwaste.dto.LabelCount;
import com.smartwaste.dto.Overview;
import com.smartwaste.dto.RisingCategory;
import com.smartwaste.dto.TrendData;
import com.smartwaste.model.Priority;
import com.smartwaste.model.Status;
import com.smartwaste.repository.AnalyticsRepository;
import com.smartwaste.repository.ComplaintRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns aggregate SQL results into the numbers, charts and decision-support answers shown to staff. */
@Service
public class AnalyticsService {
    private final AnalyticsRepository repo;
    private final ComplaintRepository complaints;

    public AnalyticsService(AnalyticsRepository repo, ComplaintRepository complaints) {
        this.repo = repo;
        this.complaints = complaints;
    }

    public Overview overview() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Status s : Status.values()) {
            byStatus.put(s.name(), 0L);
        }
        long total = 0;
        for (LabelCount row : repo.statusCounts()) {
            byStatus.put(row.label(), row.count());
            total += row.count();
        }
        long resolved = byStatus.get(Status.RESOLVED.name());
        long open = total - resolved - byStatus.get(Status.REJECTED.name());
        Double minutes = repo.averageResolutionMinutes();
        Double hours = minutes == null ? null : Math.round(minutes / 60.0 * 10) / 10.0;
        return new Overview(total, byStatus, open, resolved, repo.criticalOpen(), hours);
    }

    public List<LabelCount> categories() {
        return repo.categories();
    }

    public List<LabelCount> areas(int limit) {
        return repo.areas(limit);
    }

    /** Always returns all four levels (with 0 where there are none), most severe first. */
    public List<LabelCount> priorities() {
        Map<String, Long> counts = new HashMap<>();
        for (LabelCount row : repo.priorities()) {
            counts.put(row.label(), row.count());
        }
        List<LabelCount> result = new ArrayList<>();
        Priority[] order = {Priority.CRITICAL, Priority.HIGH, Priority.MEDIUM, Priority.LOW};
        for (Priority p : order) {
            result.add(new LabelCount(p.name(), counts.getOrDefault(p.name(), 0L)));
        }
        return result;
    }

    /** Daily counts for the last `days` days and monthly counts for the last 12 months, with zeros filled in. */
    public TrendData trends(int days) {
        int safeDays = Math.min(Math.max(days, 7), 365);
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(safeDays - 1L);
        Map<String, Long> dailyMap = new HashMap<>();
        for (LabelCount row : repo.dailyCounts(start.atStartOfDay())) {
            dailyMap.put(row.label(), row.count());
        }
        List<LabelCount> daily = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            daily.add(new LabelCount(d.toString(), dailyMap.getOrDefault(d.toString(), 0L)));
        }

        YearMonth thisMonth = YearMonth.now();
        YearMonth firstMonth = thisMonth.minusMonths(11);
        Map<String, Long> monthlyMap = new HashMap<>();
        for (LabelCount row : repo.monthlyCounts(firstMonth.atDay(1).atStartOfDay())) {
            monthlyMap.put(row.label(), row.count());
        }
        List<LabelCount> monthly = new ArrayList<>();
        for (YearMonth m = firstMonth; !m.isAfter(thisMonth); m = m.plusMonths(1)) {
            monthly.add(new LabelCount(m.toString(), monthlyMap.getOrDefault(m.toString(), 0L)));
        }
        return new TrendData(daily, monthly);
    }

    public Dashboard dashboard() {
        Overview o = overview();
        Map<String, Long> s = o.byStatus();
        return new Dashboard(o.total(), s.get("SUBMITTED"), s.get("UNDER_REVIEW"),
                s.get("ASSIGNED") + s.get("IN_PROGRESS"), s.get("RESOLVED"), s.get("REJECTED"), o.criticalOpen(),
                complaints.recent(8), trends(30).daily(), categories(), areas(5), priorities());
    }

    public DecisionSupport decisionSupport() {
        LocalDateTime now = LocalDateTime.now();
        List<LabelCount> categories = repo.categories();
        List<RisingCategory> rising = new ArrayList<>();
        for (RisingCategory c : repo.categoryTrend(now.minusDays(30), now.minusDays(60))) {
            if (c.recent() > c.previous()) {
                rising.add(c);
            }
        }
        rising.sort(Comparator.comparingLong((RisingCategory c) -> c.recent() - c.previous()).reversed());

        return new DecisionSupport(
                overview().total(),
                repo.areas(5),
                categories.isEmpty() ? null : categories.get(0),
                complaints.findOpenUrgent(10),
                repo.repeatedAreas(now.minusDays(30)),
                complaints.findOldestOpen(10),
                rising);
    }
}
