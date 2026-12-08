package com.incicop.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddCommentRequest(
        @NotBlank(message = "Comment content is required")
        @Size(min = 1, max = 2000, message = "Comment must not exceed 2000 characters")
        String content
) {
}
