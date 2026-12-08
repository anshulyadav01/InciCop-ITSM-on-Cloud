package com.incicop.notification.service;

import com.incicop.notification.dto.NotificationListResponse;
import com.incicop.notification.dto.NotificationResponse;
import com.incicop.notification.entity.Notification;
import com.incicop.notification.entity.NotificationType;
import com.incicop.notification.event.IncidentAssignedEvent;
import com.incicop.notification.event.IncidentResolvedEvent;
import com.incicop.notification.exception.ForbiddenException;
import com.incicop.notification.exception.ResourceNotFoundException;
import com.incicop.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void handleIncidentAssigned(IncidentAssignedEvent event) {
        if (event.reporterUserId() != null) {
            createIdempotentNotification(
                    event.eventId(),
                    event.reporterUserId(),
                    event.incidentId(),
                    NotificationType.INCIDENT_ASSIGNED,
                    "Incident #" + event.incidentId() + " Assigned",
                    "Your incident \"" + event.incidentTitle() + "\" has been assigned to " + event.assignedEngineerName() + "."
            );
        }

        if (event.assignedEngineerId() != null && !Objects.equals(event.assignedEngineerId(), event.reporterUserId())) {
            createIdempotentNotification(
                    event.eventId(),
                    event.assignedEngineerId(),
                    event.incidentId(),
                    NotificationType.INCIDENT_ASSIGNED,
                    "New Assignment: Incident #" + event.incidentId(),
                    "Incident \"" + event.incidentTitle() + "\" (" + event.priority() + ") has been assigned to you."
            );
        }
    }

    @Transactional
    public void handleIncidentResolved(IncidentResolvedEvent event) {
        if (event.reporterUserId() != null) {
            createIdempotentNotification(
                    event.eventId(),
                    event.reporterUserId(),
                    event.incidentId(),
                    NotificationType.INCIDENT_RESOLVED,
                    "Incident #" + event.incidentId() + " Resolved",
                    "Your incident \"" + event.incidentTitle() + "\" was resolved by " + event.assignedEngineerName() + "."
            );
        }
    }

    @Transactional(readOnly = true)
    public NotificationListResponse getUserNotifications(Long userId) {
        List<NotificationResponse> items = notificationRepository
                .findByRecipientUserIdOrderByCreatedAtDescIdDesc(userId)
                .stream()
                .map(NotificationResponse::from)
                .toList();
        long unreadCount = notificationRepository.countByRecipientUserIdAndReadFalse(userId);
        return new NotificationListResponse(items, unreadCount);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

        if (!Objects.equals(notification.getRecipientUserId(), userId)) {
            throw new ForbiddenException("You can only update your own notifications");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsRead(userId, Instant.now());
    }

    private void createIdempotentNotification(
            String eventId,
            Long recipientUserId,
            Long incidentId,
            NotificationType type,
            String title,
            String message
    ) {
        if (notificationRepository.existsByEventIdAndRecipientUserId(eventId, recipientUserId)) {
            log.debug("Duplicate eventId={} ignored for recipientUserId={}", eventId, recipientUserId);
            return;
        }

        Notification notification = new Notification();
        notification.setEventId(eventId);
        notification.setRecipientUserId(recipientUserId);
        notification.setIncidentId(incidentId);
        notification.setType(type);
        notification.setTitle(truncate(title, 160));
        notification.setMessage(truncate(message, 500));
        notification.setRead(false);

        try {
            notificationRepository.save(notification);
        } catch (DataIntegrityViolationException ex) {
            log.debug("Concurrent duplicate eventId={} ignored for recipientUserId={}", eventId, recipientUserId);
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen - 3) + "...";
    }
}
