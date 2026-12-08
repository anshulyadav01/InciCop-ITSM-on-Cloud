package com.incicop.incident.event;

import com.incicop.incident.entity.Priority;

import java.time.Instant;

public record IncidentResolvedEvent(
        String eventId,
        String eventType,
        Long incidentId,
        String incidentTitle,
        Priority priority,
        Long reporterUserId,
        Long assignedEngineerId,
        String assignedEngineerName,
        String resolutionComment,
        Instant occurredAt
) {
}
