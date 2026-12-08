package com.incicop.notification.event;

import java.time.Instant;

public record IncidentResolvedEvent(
        String eventId,
        String eventType,
        Long incidentId,
        String incidentTitle,
        String priority,
        Long reporterUserId,
        Long assignedEngineerId,
        String assignedEngineerName,
        String resolutionComment,
        Instant occurredAt
) {
}
