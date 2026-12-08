package com.smartwaste.repository;

import com.smartwaste.dto.ActionEntry;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/** SQL for `admin_actions`: an audit log of what staff did to each complaint. */
@Repository
public class ActionRepository {
    private final JdbcTemplate jdbc;

    public ActionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(long adminId, long complaintId, String action, String description, LocalDateTime at) {
        jdbc.update("INSERT INTO admin_actions (admin_id, complaint_id, action, description, created_at) "
                + "VALUES (?, ?, ?, ?, ?)", adminId, complaintId, action, description, Time.of(at));
    }

    public List<ActionEntry> listByComplaint(long complaintId) {
        return jdbc.query("SELECT a.name AS admin_name, x.action, x.description, x.created_at "
                        + "FROM admin_actions x JOIN admins a ON a.id = x.admin_id "
                        + "WHERE x.complaint_id = ? ORDER BY x.created_at DESC, x.id DESC",
                (rs, rowNum) -> new ActionEntry(rs.getString("admin_name"), rs.getString("action"),
                        rs.getString("description"), Time.read(rs, "created_at")),
                complaintId);
    }
}
