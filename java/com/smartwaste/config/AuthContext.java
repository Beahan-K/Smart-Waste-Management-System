package com.smartwaste.config;

import com.smartwaste.dto.SessionUser;
import com.smartwaste.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Helpers to read / write the logged-in user stored in the HTTP session. */
public final class AuthContext {
    public static final String KEY = "AUTH_USER";

    private AuthContext() {}

    /** Returns the logged-in user, or null when nobody is logged in. Never creates a session. */
    public static SessionUser get(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object value = session.getAttribute(KEY);
        return value instanceof SessionUser user ? user : null;
    }

    public static void login(HttpServletRequest request, SessionUser user) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();          // new session id after login (prevents session fixation)
        session.setAttribute(KEY, user);
    }

    public static void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }

    /** For citizen-only actions. */
    public static SessionUser requireUser(HttpServletRequest request) {
        SessionUser user = get(request);
        if (user == null) throw ApiException.unauthorized("Please log in to continue.");
        if (!user.isUser()) throw ApiException.forbidden("This action is only available to citizen accounts.");
        return user;
    }

    /** For staff-only actions. */
    public static SessionUser requireStaff(HttpServletRequest request) {
        SessionUser user = get(request);
        if (user == null) throw ApiException.unauthorized("Please log in to continue.");
        if (!user.isStaff()) throw ApiException.forbidden("You are not authorized to perform this action.");
        return user;
    }
}
