package com.smartwaste.service;

import com.smartwaste.dto.NotificationView;
import com.smartwaste.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Map<String, Object> list(long userId) {
        List<NotificationView> items = notifications.listForUser(userId, 50);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", items);
        body.put("unread", notifications.unreadCount(userId));
        return body;
    }

    public long unread(long userId) {
        return notifications.unreadCount(userId);
    }

    public void markRead(long userId, long notificationId) {
        notifications.markRead(notificationId, userId);
    }

    public void markAllRead(long userId) {
        notifications.markAllRead(userId);
    }
}
