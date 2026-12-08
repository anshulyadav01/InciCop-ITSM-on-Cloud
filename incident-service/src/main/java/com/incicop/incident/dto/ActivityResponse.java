package com.incicop.incident.dto;

import com.incicop.incident.entity.ActivityType;
import com.incicop.incident.entity.IncidentActivity;
import com.incicop.incident.entity.IncidentStatus;
import com.incicop.incident.entity.Role;

import java.time.Instant;

public record ActivityResponse(
        Long id,
        Long incidentId,
        ActivityType activityType,
        Long actorUserId,
        String actorName,
        Role actorRole,
        String description,
        IncidentStatus oldStatus,
        IncidentStatus newStatus,
        Instant createdAt
) {
    public static ActivityResponse from(IncidentActivity activity) {
        return new ActivityResponse(
                activity.getId(),
                activity.getIncidentId(),
                activity.getActivityType(),
                activity.getActorUserId(),
                activity.getActorName(),
                activity.getActorRole(),
                activity.getDescription(),
                activity.getOldStatus(),
                activity.getNewStatus(),
                activity.getCreatedAt()
        );
    }
}
