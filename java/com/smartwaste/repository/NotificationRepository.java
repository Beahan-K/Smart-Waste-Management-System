package com.smartwaste.repository;

import com.smartwaste.dto.NotificationView;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(long userId, Long complaintId, String message, LocalDateTime at) {
        jdbc.update("INSERT INTO notifications (user_id, complaint_id, message, is_read, created_at) "
                + "VALUES (?, ?, ?, 0, ?)", userId, complaintId, message, Time.of(at));
    }

    public List<NotificationView> listForUser(long userId, int limit) {
        return jdbc.query("SELECT id, complaint_id, message, is_read, created_at FROM notifications "
                        + "WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT ?",
                (rs, rowNum) -> {
                    long cid = rs.getLong("complaint_id");
                    Long complaintId = rs.wasNull() ? null : cid;
                    return new NotificationView(rs.getLong("id"), complaintId, rs.getString("message"),
                            rs.getBoolean("is_read"), Time.read(rs, "created_at"));
                }, userId, limit);
    }

    public long unreadCount(long userId) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0",
                Long.class, userId);
        return count == null ? 0 : count;
    }

    public void markRead(long id, long userId) {
        jdbc.update("UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?", id, userId);
    }

    public void markAllRead(long userId) {
        jdbc.update("UPDATE notifications SET is_read = 1 WHERE user_id = ?", userId);
    }
}
