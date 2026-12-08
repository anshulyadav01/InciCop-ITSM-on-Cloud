package com.incicop.incident.dto;

public record IncidentStatsResponse(
        long totalCount,
        long openCount,
        long assignedCount,
        long inProgressCount,
        long resolvedCount
) {
}
