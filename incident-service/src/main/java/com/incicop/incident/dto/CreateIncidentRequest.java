package com.incicop.incident.dto;

import com.incicop.incident.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateIncidentRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 3, max = 200, message = "Title must be between 3 and 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 5, max = 5000, message = "Description must be between 5 and 5000 characters")
        String description,

        @NotNull(message = "Priority is required")
        Priority priority,

        @NotBlank(message = "Initial comment is required")
        @Size(min = 2, max = 2000, message = "Initial comment must be between 2 and 2000 characters")
        String initialComment
) {
}
