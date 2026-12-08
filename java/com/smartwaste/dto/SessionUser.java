package com.smartwaste.dto;

import java.io.Serializable;

/** What we remember in the HTTP session after login. role is USER (citizen) or ADMIN (any staff account). */
public record SessionUser(long id, String name, String role, String staffRole) implements Serializable {
    public boolean isStaff() { return "ADMIN".equals(role); }

    public boolean isUser() { return "USER".equals(role); }

    public boolean isStaffAdmin() { return isStaff() && "ADMIN".equals(staffRole); }
}
