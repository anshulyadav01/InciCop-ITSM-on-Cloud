package com.incicop.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveIncidentRequest(
        @NotBlank(message = "Resolution comment is required")
        @Size(min = 3, max = 2000, message = "Resolution comment must be between 3 and 2000 characters")
        String resolutionComment
) {
}
