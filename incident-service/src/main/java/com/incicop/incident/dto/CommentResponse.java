package com.incicop.incident.dto;

import com.incicop.incident.entity.IncidentComment;
import com.incicop.incident.entity.Role;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long incidentId,
        Long authorUserId,
        String authorName,
        Role authorRole,
        String content,
        Instant createdAt
) {
    public static CommentResponse from(IncidentComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getIncidentId(),
                comment.getAuthorUserId(),
                comment.getAuthorName(),
                comment.getAuthorRole(),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }
}
