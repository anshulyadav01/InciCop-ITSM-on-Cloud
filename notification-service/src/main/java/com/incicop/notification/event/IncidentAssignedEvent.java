package com.incicop.notification.event;

import java.time.Instant;

public record IncidentAssignedEvent(
        String eventId,
        String eventType,
        Long incidentId,
        String incidentTitle,
        String priority,
        Long reporterUserId,
        String reporterName,
        Long assignedEngineerId,
        String assignedEngineerName,
        Instant occurredAt
) {
}
