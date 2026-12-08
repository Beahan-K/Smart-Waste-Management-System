package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public Map<String, Object> list(HttpServletRequest request) {
        return notifications.list(AuthContext.requireUser(request).id());
    }

    @PostMapping("/read-all")
    public Map<String, String> readAll(HttpServletRequest request) {
        notifications.markAllRead(AuthContext.requireUser(request).id());
        return Map.of("message", "All notifications marked as read.");
    }

    @PostMapping("/{id:\\d+}/read")
    public Map<String, String> read(@PathVariable long id, HttpServletRequest request) {
        notifications.markRead(AuthContext.requireUser(request).id(), id);
        return Map.of("message", "Marked as read.");
    }
}
