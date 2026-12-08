package com.smartwaste.config;

import com.smartwaste.dto.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

/**
 * Runs before every /api/** request and enforces:
 *  1. CSRF guard: any request that changes data must carry the header "X-Requested-With: XMLHttpRequest"
 *     (browsers will not add this header to a request sent from another website).
 *  2. Authentication: only the public endpoints below can be used without logging in.
 *  3. Authorization: admin/analytics/report endpoints are for staff only.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Set<String> PUBLIC_EXACT = Set.of(
            "/api/auth/register", "/api/auth/login", "/api/auth/admin/login", "/api/auth/forgot-password",
            "/api/auth/logout", "/api/auth/me");
    private static final List<String> PUBLIC_PREFIX = List.of("/api/public/", "/api/complaints/track/");
    private static final List<String> STAFF_PREFIX = List.of("/api/admin/", "/api/analytics/", "/api/reports/",
            "/api/ai/analyze/");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        response.setHeader("Cache-Control", "no-store");
        String method = request.getMethod();
        String path = request.getRequestURI();

        boolean readOnly = method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS");
        if (!readOnly && !"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return deny(response, 403, "The request was blocked for security reasons. Please reload the page.");
        }
        if (isPublic(path)) {
            return true;
        }
        SessionUser user = AuthContext.get(request);
        if (user == null) {
            return deny(response, 401, "Please log in to continue.");
        }
        if (isStaffOnly(path) && !user.isStaff()) {
            return deny(response, 403, "You are not authorized to perform this action.");
        }
        return true;
    }

    private static boolean isPublic(String path) {
        if (PUBLIC_EXACT.contains(path)) return true;
        for (String prefix : PUBLIC_PREFIX) {
            if (path.startsWith(prefix)) return true;
        }
        return false;
    }

    private static boolean isStaffOnly(String path) {
        for (String prefix : STAFF_PREFIX) {
            if (path.startsWith(prefix)) return true;
        }
        return false;
    }

    private static boolean deny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"error\":\"" + message + "\"}");
        return false;
    }
}
