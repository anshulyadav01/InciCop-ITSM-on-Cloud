package com.incicop.notification.dto;

import com.incicop.notification.entity.Notification;
import com.incicop.notification.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long incidentId,
        NotificationType type,
        String title,
        String message,
        boolean read,
        Instant createdAt,
        Instant readAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getIncidentId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.getCreatedAt(),
                n.getReadAt()
        );
    }
}
