package com.incicop.incident.dto;

import com.incicop.incident.entity.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateStatusRequest(
        @NotNull(message = "Target status is required")
        IncidentStatus status,

        @Size(max = 2000, message = "Comment must not exceed 2000 characters")
        String comment
) {
}
