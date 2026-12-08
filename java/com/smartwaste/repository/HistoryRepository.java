package com.smartwaste.repository;

import com.smartwaste.dto.StatusEntry;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/** SQL for `complaint_status_history`: one row every time a complaint changes status. */
@Repository
public class HistoryRepository {
    private final JdbcTemplate jdbc;

    public HistoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(long complaintId, String oldStatus, String newStatus, String changedBy, String remarks,
                    LocalDateTime at) {
        jdbc.update("INSERT INTO complaint_status_history (complaint_id, old_status, new_status, changed_by, "
                        + "remarks, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                complaintId, oldStatus, newStatus, changedBy, remarks, Time.of(at));
    }

    public List<StatusEntry> list(long complaintId) {
        return jdbc.query("SELECT old_status, new_status, changed_by, remarks, created_at "
                        + "FROM complaint_status_history WHERE complaint_id = ? ORDER BY created_at, id",
                (rs, rowNum) -> new StatusEntry(rs.getString("old_status"), rs.getString("new_status"),
                        rs.getString("changed_by"), rs.getString("remarks"), Time.read(rs, "created_at")),
                complaintId);
    }
}
