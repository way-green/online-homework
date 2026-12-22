package com.codehive.homework.service;

import com.codehive.homework.entity.Notification;
import com.codehive.homework.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;

    public void send(Long userId, String title, String content, String type) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setType(type);
        notificationMapper.insert(n);
    }

    public Map<String, Object> myNotifications(Long userId) {
        List<Notification> list = notificationMapper.listByUser(userId);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("list", list);
        map.put("unread", notificationMapper.unreadCount(userId));
        return map;
    }

    public int unreadCount(Long userId) {
        return notificationMapper.unreadCount(userId);
    }

    public void markRead(Long id, Long userId) {
        notificationMapper.markRead(id, userId);
    }

    public void markAllRead(Long userId) {
        notificationMapper.markAllRead(userId);
    }
}