package com.incicop.incident.dto;

import com.incicop.incident.entity.Incident;
import com.incicop.incident.entity.IncidentStatus;
import com.incicop.incident.entity.Priority;

import java.time.Instant;

public record IncidentResponse(
        Long id,
        String title,
        String description,
        String descriptionPreview,
        Priority priority,
        IncidentStatus status,
        Long createdByUserId,
        String createdByName,
        Long assignedEngineerId,
        String assignedEngineerName,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt
) {
    public static IncidentResponse from(Incident incident) {
        String desc = incident.getDescription();
        String preview = desc.length() <= 140 ? desc : desc.substring(0, 137) + "...";
        return new IncidentResponse(
                incident.getId(),
                incident.getTitle(),
                desc,
                preview,
                incident.getPriority(),
                incident.getStatus(),
                incident.getCreatedByUserId(),
                incident.getCreatedByName(),
                incident.getAssignedEngineerId(),
                incident.getAssignedEngineerName(),
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getResolvedAt()
        );
    }
}
