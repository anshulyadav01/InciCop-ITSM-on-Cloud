package com.incicop.notification.event;

import com.incicop.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class IncidentEventListener {

    private static final Logger log = LoggerFactory.getLogger(IncidentEventListener.class);

    private final NotificationService notificationService;

    public IncidentEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = "${app.rabbitmq.queues.incident-assigned}")
    public void onIncidentAssigned(IncidentAssignedEvent event) {
        log.info("Received IncidentAssignedEvent eventId={} incidentId={}", event.eventId(), event.incidentId());
        notificationService.handleIncidentAssigned(event);
    }

    @RabbitListener(queues = "${app.rabbitmq.queues.incident-resolved}")
    public void onIncidentResolved(IncidentResolvedEvent event) {
        log.info("Received IncidentResolvedEvent eventId={} incidentId={}", event.eventId(), event.incidentId());
        notificationService.handleIncidentResolved(event);
    }
}
