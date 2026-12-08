package com.incicop.notification.service;

import com.incicop.notification.entity.Notification;
import com.incicop.notification.event.IncidentAssignedEvent;
import com.incicop.notification.event.IncidentResolvedEvent;
import com.incicop.notification.exception.ForbiddenException;
import com.incicop.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceUnitTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    @Test
    void handleIncidentAssignedCreatesNotificationsForReporterAndEngineer() {
        IncidentAssignedEvent event = new IncidentAssignedEvent(
                "evt-1",
                "INCIDENT_ASSIGNED",
                12L,
                "Payment timeout",
                "HIGH",
                10L,
                "Alice",
                20L,
                "Bob",
                Instant.now()
        );

        when(notificationRepository.existsByEventIdAndRecipientUserId("evt-1", 10L)).thenReturn(false);
        when(notificationRepository.existsByEventIdAndRecipientUserId("evt-1", 20L)).thenReturn(false);

        notificationService.handleIncidentAssigned(event);

        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void duplicateEventIsIgnoredIdempotently() {
        IncidentResolvedEvent event = new IncidentResolvedEvent(
                "evt-2",
                "INCIDENT_RESOLVED",
                12L,
                "Payment timeout",
                "HIGH",
                10L,
                20L,
                "Bob",
                "Fixed timeout",
                Instant.now()
        );

        when(notificationRepository.existsByEventIdAndRecipientUserId("evt-2", 10L)).thenReturn(true);

        notificationService.handleIncidentResolved(event);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAsReadRejectsOtherUser() {
        Notification notification = new Notification();
        notification.setId(5L);
        notification.setRecipientUserId(10L);

        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> notificationService.markAsRead(5L, 99L))
                .isInstanceOf(ForbiddenException.class);
    }
}
