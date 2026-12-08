package com.incicop.incident.dto;

import java.util.List;

public record IncidentDetailResponse(
        IncidentResponse incident,
        List<CommentResponse> comments,
        List<ActivityResponse> activities
) {
}
