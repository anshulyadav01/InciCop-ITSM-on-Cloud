package com.incicop.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AssignIncidentRequest(
        @NotNull(message = "Engineer ID is required")
        Long engineerId,

        @NotBlank(message = "Engineer name is required")
        String engineerName
) {
}
