package com.smartwaste.repository;

import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** SQL for `complaint_ai_analysis` (one analysis per complaint; re-running replaces it). */
@Repository
public class AnalysisRepository {
    private final JdbcTemplate jdbc;

    public AnalysisRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void replace(long complaintId, AiAnalysis a, LocalDateTime now) {
        jdbc.update("DELETE FROM complaint_ai_analysis WHERE complaint_id = ?", complaintId);
        jdbc.update("INSERT INTO complaint_ai_analysis (complaint_id, ai_category, ai_priority, ai_summary, "
                        + "suggested_action, reason, confidence, analysis_source, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                complaintId, a.aiCategory(), a.aiPriority(), a.aiSummary(), a.suggestedAction(), a.reason(),
                a.confidence(), a.source(), Time.of(now));
    }

    public Optional<AiAnalysis> findByComplaintId(long complaintId) {
        List<AiAnalysis> rows = jdbc.query(
                "SELECT ai_category, ai_priority, ai_summary, suggested_action, reason, confidence, "
                        + "analysis_source, created_at FROM complaint_ai_analysis WHERE complaint_id = ?",
                (rs, rowNum) -> new AiAnalysis(rs.getString("ai_category"), rs.getString("ai_priority"),
                        rs.getString("ai_summary"), rs.getString("suggested_action"), rs.getString("reason"),
                        rs.getString("confidence"), rs.getString("analysis_source"), Time.read(rs, "created_at")),
                complaintId);
        return rows.stream().findFirst();
    }
}
