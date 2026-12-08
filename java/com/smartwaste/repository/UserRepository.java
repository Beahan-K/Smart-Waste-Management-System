package com.smartwaste.repository;

import com.smartwaste.model.User;
import com.smartwaste.util.JdbcHelper;
import com.smartwaste.util.Time;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** All SQL for the `users` table. Every query uses "?" placeholders (prepared statements). */
@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    private static final RowMapper<User> MAPPER = (rs, rowNum) -> new User(
            rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("phone"),
            rs.getString("password_hash"), rs.getString("address"), rs.getString("area"),
            Time.read(rs, "created_at"));

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<User> findByEmail(String email) {
        List<User> rows = jdbc.query("SELECT * FROM users WHERE email = ?", MAPPER, email);
        return rows.stream().findFirst();
    }

    public Optional<User> findById(long id) {
        List<User> rows = jdbc.query("SELECT * FROM users WHERE id = ?", MAPPER, id);
        return rows.stream().findFirst();
    }

    public boolean emailExists(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        return count != null && count > 0;
    }

    public long insert(String name, String email, String phone, String passwordHash, String address, String area,
                       LocalDateTime now) {
        return JdbcHelper.insertReturningId(jdbc,
                "INSERT INTO users (name, email, phone, password_hash, address, area, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                name, email, phone, passwordHash, address, area, Time.of(now), Time.of(now));
    }

    public void updateProfile(long id, String name, String phone, String address, String area, LocalDateTime now) {
        jdbc.update("UPDATE users SET name = ?, phone = ?, address = ?, area = ?, updated_at = ? WHERE id = ?",
                name, phone, address, area, Time.of(now), id);
    }

    public void updatePassword(long id, String passwordHash, LocalDateTime now) {
        jdbc.update("UPDATE users SET password_hash = ?, updated_at = ? WHERE id = ?", passwordHash, Time.of(now), id);
    }
}
