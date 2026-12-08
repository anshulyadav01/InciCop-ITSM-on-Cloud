package com.incicop.notification.controller;

import com.incicop.notification.dto.NotificationListResponse;
import com.incicop.notification.dto.NotificationResponse;
import com.incicop.notification.dto.UnreadCountResponse;
import com.incicop.notification.security.AuthenticatedUser;
import com.incicop.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<NotificationListResponse> getNotifications(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(notificationService.getUserNotifications(principal.userId()));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(new UnreadCountResponse(notificationService.getUnreadCount(principal.userId())));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(notificationService.markAsRead(id, principal.userId()));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(@AuthenticationPrincipal AuthenticatedUser principal) {
        int updated = notificationService.markAllAsRead(principal.userId());
        return ResponseEntity.ok(Map.of("updatedCount", updated));
    }
}
