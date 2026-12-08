package com.smartwaste.repository;

import com.smartwaste.dto.OfficerView;
import com.smartwaste.model.Admin;
import com.smartwaste.util.JdbcHelper;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class AdminRepository {
    private final JdbcTemplate jdbc;

    private static final RowMapper<Admin> MAPPER = (rs, rowNum) -> new Admin(
            rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash"),
            rs.getString("role"), Time.read(rs, "created_at"));

    public AdminRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Admin> findByEmail(String email) {
        List<Admin> rows = jdbc.query("SELECT * FROM admins WHERE email = ?", MAPPER, email);
        return rows.stream().findFirst();
    }

    public Optional<Admin> findById(long id) {
        List<Admin> rows = jdbc.query("SELECT * FROM admins WHERE id = ?", MAPPER, id);
        return rows.stream().findFirst();
    }

    public boolean emailExists(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM admins WHERE email = ?", Integer.class, email);
        return count != null && count > 0;
    }

    public long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM admins", Long.class);
        return count == null ? 0 : count;
    }

    public List<OfficerView> listAll() {
        return jdbc.query("SELECT id, name, email, role FROM admins ORDER BY name",
                (rs, rowNum) -> new OfficerView(rs.getLong("id"), rs.getString("name"), rs.getString("email"),
                        rs.getString("role")));
    }

    public long insert(String name, String email, String passwordHash, String role, LocalDateTime now) {
        return JdbcHelper.insertReturningId(jdbc,
                "INSERT INTO admins (name, email, password_hash, role, created_at) VALUES (?, ?, ?, ?, ?)",
                name, email, passwordHash, role, Time.of(now));
    }
}
