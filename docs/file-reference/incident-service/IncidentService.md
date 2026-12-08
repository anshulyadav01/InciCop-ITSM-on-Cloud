# `IncidentService.java`

- **Source Path**: [IncidentService.java](file:///e:/InciCop/incident-service/src/main/java/com/incicop/incident/service/IncidentService.java)
- **Purpose**: Enforces all InciCop incident lifecycle rules, role/ownership checks, state transitions, comment logging, activity auditing, and event publishing.

## Key Business Rules
- `createIncident`: Restricted to `Role.USER`; initializes `status = OPEN`, `assignedEngineerId = null`, saves initial comment and `INCIDENT_CREATED` activity.
- `pickUpIncident` / `assignIncident`: Uses `IncidentRepository.claimUnassignedIncident` to guarantee atomic single-engineer assignment (`409 Conflict` on race).
- `updateStatus` / `resolveIncident`: Validates transitions against `ALLOWED_TRANSITIONS` (`OPEN -> ASSIGNED`, `ASSIGNED -> IN_PROGRESS`, `IN_PROGRESS -> RESOLVED`), checks assigned engineer or `ADMIN`, and requires non-blank resolution comment.
- `addComment`: Allows reporter, assigned engineer, or `ADMIN`; records `COMMENT_ADDED` activity.
- `listIncidents` / `getIncidentDetails`: Enforces scope & read authorization per role.

## Safe Modifications
- Extend `ALLOWED_TRANSITIONS` carefully only if introducing new lifecycle states (e.g., reopening) alongside corresponding frontend & test updates.
