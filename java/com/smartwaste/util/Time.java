package com.smartwaste.util;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** Small helpers so every timestamp is created by Java (consistent time zone) and read back safely. */
public final class Time {
    private Time() {}

    public static Timestamp of(LocalDateTime t) {
        return t == null ? null : Timestamp.valueOf(t);
    }

    public static LocalDateTime read(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }
}
