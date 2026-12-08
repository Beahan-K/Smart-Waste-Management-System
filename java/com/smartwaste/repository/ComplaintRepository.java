package com.smartwaste.repository;

import com.smartwaste.dto.ComplaintDetail;
import com.smartwaste.dto.ComplaintFilter;
import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.PageResult;
import com.smartwaste.dto.LabelCount;
import com.smartwaste.util.JdbcHelper;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** All SQL for the `complaints` table (lists, search/filter/sort, details and updates). */
@Repository
public class ComplaintRepository {
    private final JdbcTemplate jdbc;

    private static final String LIST_SELECT =
            "SELECT c.id, c.complaint_code, c.title, c.category, c.area, c.location, c.priority, c.status, "
                    + "u.name AS user_name, a.name AS officer_name, c.created_at, c.updated_at "
                    + "FROM complaints c "
                    + "JOIN users u ON u.id = c.user_id "
                    + "LEFT JOIN admins a ON a.id = c.assigned_admin_id ";

    private static final String DETAIL_SELECT =
            "SELECT c.*, u.name AS user_name, u.phone AS user_phone, a.name AS officer_name "
                    + "FROM complaints c "
                    + "JOIN users u ON u.id = c.user_id "
                    + "LEFT JOIN admins a ON a.id = c.assigned_admin_id ";

    // Only these sort options are allowed, so user input never reaches the SQL text.
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "date", "c.created_at",
            "code", "c.complaint_code",
            "category", "c.category",
            "area", "c.area",
            "priority", "FIELD(c.priority, 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL')",
            "status", "FIELD(c.status, 'SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')");

    private static final RowMapper<ComplaintSummary> SUMMARY_MAPPER = (rs, rowNum) -> new ComplaintSummary(
            rs.getLong("id"), rs.getString("complaint_code"), rs.getString("title"), rs.getString("category"),
            rs.getString("area"), rs.getString("location"), rs.getString("priority"), rs.getString("status"),
            rs.getString("user_name"), rs.getString("officer_name"),
            Time.read(rs, "created_at"), Time.read(rs, "updated_at"));

    private static final RowMapper<ComplaintDetail> DETAIL_MAPPER = (rs, rowNum) -> {
        Date incident = rs.getDate("incident_date");
        long assigned = rs.getLong("assigned_admin_id");
        Long assignedId = rs.wasNull() ? null : assigned;
        return new ComplaintDetail(
                rs.getLong("id"), rs.getString("complaint_code"), rs.getLong("user_id"),
                rs.getString("user_name"), rs.getString("user_phone"),
                rs.getString("title"), rs.getString("description"), rs.getString("category"),
                rs.getString("location"), rs.getString("area"),
                incident == null ? null : incident.toLocalDate(),
                rs.getString("additional_details"), rs.getString("image_path"),
                rs.getString("priority"), rs.getString("status"),
                assignedId, rs.getString("officer_name"), rs.getString("resolution_notes"),
                Time.read(rs, "created_at"), Time.read(rs, "updated_at"), Time.read(rs, "resolved_at"),
                null, List.of());
    };

    public ComplaintRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---------- create ----------

    /** Inserts a complaint with a temporary code; call setCode() right after when the real id is known. */
    public long insert(long userId, String title, String description, String category, String location, String area,
                       LocalDate incidentDate, String additionalDetails, String imageUrl, String priority,
                       LocalDateTime createdAt) {
        String tempCode = "TMP-" + UUID.randomUUID().toString().substring(0, 12);
        return JdbcHelper.insertReturningId(jdbc,
                "INSERT INTO complaints (complaint_code, user_id, title, description, category, location, area, "
                        + "incident_date, additional_details, image_path, priority, status, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'SUBMITTED', ?, ?)",
                tempCode, userId, title, description, category, location, area, Date.valueOf(incidentDate),
                additionalDetails, imageUrl, priority, Time.of(createdAt), Time.of(createdAt));
    }

    public void setCode(long id, String code) {
        jdbc.update("UPDATE complaints SET complaint_code = ? WHERE id = ?", code, id);
    }

    // ---------- read ----------

    public Optional<ComplaintDetail> findDetailById(long id) {
        List<ComplaintDetail> rows = jdbc.query(DETAIL_SELECT + "WHERE c.id = ?", DETAIL_MAPPER, id);
        return rows.stream().findFirst();
    }

    public Optional<ComplaintDetail> findDetailByCode(String code) {
        List<ComplaintDetail> rows = jdbc.query(DETAIL_SELECT + "WHERE c.complaint_code = ?", DETAIL_MAPPER, code);
        return rows.stream().findFirst();
    }

    /** Search + filter + sort + paging in one query. Used by both "My complaints" and the admin list. */
    public PageResult<ComplaintSummary> search(ComplaintFilter f) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (f.userId() != null) {
            where.append(" AND c.user_id = ?");
            params.add(f.userId());
        }
        if (notBlank(f.status())) {
            where.append(" AND c.status = ?");
            params.add(f.status());
        }
        if (notBlank(f.priority())) {
            where.append(" AND c.priority = ?");
            params.add(f.priority());
        }
        if (notBlank(f.category())) {
            where.append(" AND c.category = ?");
            params.add(f.category());
        }
        if (notBlank(f.area())) {
            where.append(" AND c.area = ?");
            params.add(f.area());
        }
        if (notBlank(f.search())) {
            where.append(" AND (c.complaint_code LIKE ? OR c.title LIKE ? OR c.description LIKE ? "
                    + "OR c.location LIKE ? OR c.area LIKE ?)");
            String like = "%" + f.search().trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM complaints c " + where, Long.class, params.toArray());

        String sortColumn = SORT_COLUMNS.getOrDefault(f.sort() == null ? "date" : f.sort(), "c.created_at");
        String direction = "asc".equalsIgnoreCase(f.order()) ? "ASC" : "DESC";
        int size = Math.min(Math.max(f.size(), 1), 100);
        int page = Math.max(f.page(), 1);

        List<Object> listParams = new ArrayList<>(params);
        listParams.add(size);
        listParams.add((page - 1) * size);

        List<ComplaintSummary> items = jdbc.query(
                LIST_SELECT + where + " ORDER BY " + sortColumn + " " + direction + ", c.id DESC LIMIT ? OFFSET ?",
                SUMMARY_MAPPER, listParams.toArray());

        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    /** Every complaint matching a report type (all / resolved / pending), newest first. Used by CSV export. */
    public List<ComplaintSummary> findForReport(String type) {
        String where = switch (type) {
            case "resolved" -> " WHERE c.status = 'RESOLVED' ";
            case "pending" -> " WHERE c.status NOT IN ('RESOLVED', 'REJECTED') ";
            default -> " ";
        };
        return jdbc.query(LIST_SELECT + where + "ORDER BY c.created_at DESC, c.id DESC", SUMMARY_MAPPER);
    }

    public List<ComplaintSummary> recent(int limit) {
        return jdbc.query(LIST_SELECT + "ORDER BY c.created_at DESC, c.id DESC LIMIT ?", SUMMARY_MAPPER, limit);
    }

    /** Open (not resolved / rejected) HIGH and CRITICAL complaints, most severe and oldest first. */
    public List<ComplaintSummary> findOpenUrgent(int limit) {
        return jdbc.query(LIST_SELECT
                + "WHERE c.status NOT IN ('RESOLVED', 'REJECTED') AND c.priority IN ('CRITICAL', 'HIGH') "
                + "ORDER BY FIELD(c.priority, 'CRITICAL', 'HIGH'), c.created_at ASC LIMIT ?", SUMMARY_MAPPER, limit);
    }

    /** Open complaints that have waited the longest. */
    public List<ComplaintSummary> findOldestOpen(int limit) {
        return jdbc.query(LIST_SELECT
                + "WHERE c.status NOT IN ('RESOLVED', 'REJECTED') ORDER BY c.created_at ASC LIMIT ?",
                SUMMARY_MAPPER, limit);
    }

    /** Status -> count for one citizen (used on the user dashboard). */
    public List<LabelCount> statusCountsForUser(long userId) {
        return jdbc.query("SELECT status AS label, COUNT(*) AS cnt FROM complaints WHERE user_id = ? GROUP BY status",
                (rs, rowNum) -> new LabelCount(rs.getString("label"), rs.getLong("cnt")), userId);
    }

    // ---------- update ----------

    public void updateEditable(long id, String title, String description, String location, String area,
                               String additionalDetails, LocalDateTime at) {
        jdbc.update("UPDATE complaints SET title = ?, description = ?, location = ?, area = ?, "
                        + "additional_details = ?, updated_at = ? WHERE id = ?",
                title, description, location, area, additionalDetails, Time.of(at), id);
    }

    /** resolvedAt is only given when the new status is RESOLVED; otherwise the old value is kept. */
    public void updateStatus(long id, String status, LocalDateTime resolvedAt, LocalDateTime at) {
        jdbc.update("UPDATE complaints SET status = ?, resolved_at = COALESCE(?, resolved_at), updated_at = ? "
                + "WHERE id = ?", status, Time.of(resolvedAt), Time.of(at), id);
    }

    public void assign(long id, long adminId, LocalDateTime at) {
        jdbc.update("UPDATE complaints SET assigned_admin_id = ?, updated_at = ? WHERE id = ?",
                adminId, Time.of(at), id);
    }

    public void updatePriority(long id, String priority, LocalDateTime at) {
        jdbc.update("UPDATE complaints SET priority = ?, updated_at = ? WHERE id = ?", priority, Time.of(at), id);
    }

    public void appendNote(long id, String noteLine, LocalDateTime at) {
        jdbc.update("UPDATE complaints SET resolution_notes = CONCAT_WS(CHAR(10), NULLIF(resolution_notes, ''), ?), "
                + "updated_at = ? WHERE id = ?", noteLine, Time.of(at), id);
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM complaints WHERE id = ?", id);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
