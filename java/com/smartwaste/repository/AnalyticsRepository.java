package com.smartwaste.repository;

import com.smartwaste.dto.LabelCount;
import com.smartwaste.dto.RepeatedArea;
import com.smartwaste.dto.RisingCategory;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/** Read-only aggregate queries (GROUP BY / COUNT / AVG) behind the dashboards, analytics and decision support. */
@Repository
public class AnalyticsRepository {
    private final JdbcTemplate jdbc;

    private static final RowMapper<LabelCount> LABEL_COUNT = (rs, rowNum) ->
            new LabelCount(rs.getString("label"), rs.getLong("cnt"));

    public AnalyticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<LabelCount> statusCounts() {
        return jdbc.query("SELECT status AS label, COUNT(*) AS cnt FROM complaints GROUP BY status", LABEL_COUNT);
    }

    public long criticalOpen() {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM complaints WHERE priority = 'CRITICAL' "
                + "AND status NOT IN ('RESOLVED', 'REJECTED')", Long.class);
        return n == null ? 0 : n;
    }

    /** Average minutes between creation and resolution; null when nothing has been resolved yet. */
    public Double averageResolutionMinutes() {
        return jdbc.queryForObject("SELECT AVG(TIMESTAMPDIFF(MINUTE, created_at, resolved_at)) FROM complaints "
                + "WHERE status = 'RESOLVED' AND resolved_at IS NOT NULL", Double.class);
    }

    public List<LabelCount> categories() {
        return jdbc.query("SELECT category AS label, COUNT(*) AS cnt FROM complaints GROUP BY category "
                + "ORDER BY cnt DESC, label", LABEL_COUNT);
    }

    public List<LabelCount> areas(int limit) {
        return jdbc.query("SELECT area AS label, COUNT(*) AS cnt FROM complaints GROUP BY area "
                + "ORDER BY cnt DESC, label LIMIT ?", LABEL_COUNT, limit);
    }

    public List<LabelCount> priorities() {
        return jdbc.query("SELECT priority AS label, COUNT(*) AS cnt FROM complaints GROUP BY priority", LABEL_COUNT);
    }

    public List<LabelCount> dailyCounts(LocalDateTime from) {
        return jdbc.query("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS label, COUNT(*) AS cnt FROM complaints "
                + "WHERE created_at >= ? GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') ORDER BY label",
                LABEL_COUNT, Time.of(from));
    }

    public List<LabelCount> monthlyCounts(LocalDateTime from) {
        return jdbc.query("SELECT DATE_FORMAT(created_at, '%Y-%m') AS label, COUNT(*) AS cnt FROM complaints "
                + "WHERE created_at >= ? GROUP BY DATE_FORMAT(created_at, '%Y-%m') ORDER BY label",
                LABEL_COUNT, Time.of(from));
    }

    /** Same area + same category reported at least twice since `from`. */
    public List<RepeatedArea> repeatedAreas(LocalDateTime from) {
        return jdbc.query("SELECT area, category, COUNT(*) AS cnt FROM complaints WHERE created_at >= ? "
                        + "GROUP BY area, category HAVING COUNT(*) >= 2 ORDER BY cnt DESC, area LIMIT 10",
                (rs, rowNum) -> new RepeatedArea(rs.getString("area"), rs.getString("category"), rs.getLong("cnt")),
                Time.of(from));
    }

    /** Complaints per category in the recent window versus the window just before it. */
    public List<RisingCategory> categoryTrend(LocalDateTime recentStart, LocalDateTime previousStart) {
        return jdbc.query("SELECT category, "
                        + "SUM(CASE WHEN created_at >= ? THEN 1 ELSE 0 END) AS recent_count, "
                        + "SUM(CASE WHEN created_at < ? THEN 1 ELSE 0 END) AS previous_count "
                        + "FROM complaints WHERE created_at >= ? GROUP BY category",
                (rs, rowNum) -> new RisingCategory(rs.getString("category"), rs.getLong("recent_count"),
                        rs.getLong("previous_count")),
                Time.of(recentStart), Time.of(recentStart), Time.of(previousStart));
    }
}
