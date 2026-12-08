package com.incicop.incident.event;

import com.incicop.incident.entity.Priority;

import java.time.Instant;

public record IncidentAssignedEvent(
        String eventId,
        String eventType,
        Long incidentId,
        String incidentTitle,
        Priority priority,
        Long reporterUserId,
        String reporterName,
        Long assignedEngineerId,
        String assignedEngineerName,
        Instant occurredAt
) {
}
