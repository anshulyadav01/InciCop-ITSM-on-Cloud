# Incident Lifecycle & Business Rules

## State Machine Diagram

```mermaid
stateDiagram-v2
    [*] --> OPEN: USER creates incident
    OPEN --> ASSIGNED: ENGINEER picks up / ADMIN assigns
    ASSIGNED --> IN_PROGRESS: Assigned ENGINEER starts investigation
    IN_PROGRESS --> RESOLVED: Assigned ENGINEER resolves with comment
    RESOLVED --> [*]
```

## Enforced Transition Rules

`IncidentService` maintains an explicit transition table:
- `OPEN -> ASSIGNED` (via atomic pickup/assign only)
- `ASSIGNED -> IN_PROGRESS`
- `IN_PROGRESS -> RESOLVED`

All other transitions—including `OPEN -> RESOLVED`, `OPEN -> IN_PROGRESS`, `ASSIGNED -> RESOLVED`, and `RESOLVED -> IN_PROGRESS`—are rejected with `409 Conflict`.

## Role & Ownership Matrix

| Operation | `USER` | `ENGINEER` | `ADMIN` |
| --- | --- | --- | --- |
| Create incident | Own (`createdByUserId` from JWT) | Forbidden (`403`) | Forbidden (`403`) |
| View incident | Own reported only | Unassigned `OPEN` or assigned to self | Any |
| Pick up `OPEN` incident | Forbidden (`403`) | Allowed (atomic claim) | Allowed |
| Assign specific engineer | Forbidden (`403`) | Forbidden (`403`) | Allowed (atomic claim on `OPEN`) |
| Start investigation (`IN_PROGRESS`) | Forbidden (`403`) | Assigned engineer only | Allowed |
| Resolve (`RESOLVED`) | Forbidden (`403`) | Assigned engineer only (mandatory comment) | Allowed (mandatory comment) |
| Add comment | Own reported incident only | Assigned incident only | Allowed |
