# System Design

## Design Goals

- **Simplicity & Reliability**: Three focused domain services (`identity-service`, `incident-service`, `notification-service`) plus one `api-gateway`.
- **Concurrency Safety**: Prevent race conditions when multiple engineers click **Pick Up** on the same `OPEN` ticket simultaneously.
- **Portability for Future DevOps**: All hostnames, ports, database credentials, RabbitMQ settings, CORS origins, and JWT secrets are externalized via environment variables in `application.yml` and `.env.example`.

## Concurrency & Data Consistency

### Atomic Ticket Pickup
Instead of a read-then-write check (`findById` followed by `save`), `IncidentRepository.claimUnassignedIncident(...)` executes a single atomic conditional update:

```sql
UPDATE incidents
SET assigned_engineer_id = :engineerId,
    assigned_engineer_name = :engineerName,
    status = 'ASSIGNED',
    updated_at = :now,
    version = version + 1
WHERE id = :id
  AND status = 'OPEN'
  AND assigned_engineer_id IS NULL
```

MySQL InnoDB acquires an exclusive row lock during this `UPDATE`. If two engineers submit `POST /api/incidents/{id}/pickup` concurrently:
- Thread A matches the `WHERE` predicate and updates `1` row (`200 OK`).
- Thread B executes after Thread A commits, matches `0` rows because `status` is now `'ASSIGNED'` and `assigned_engineer_id` is non-null, and throws `ConflictException` (`409 Conflict`).

### Transactional Event Publishing
`IncidentEventPublisher` registers a `TransactionSynchronization.afterCommit()` callback so RabbitMQ messages are sent only after MySQL commits the incident assignment or resolution.

### Idempotent Notification Consumption
`notification-service` enforces uniqueness at both the application check (`existsByEventIdAndRecipientUserId`) and database constraint (`uk_notifications_event_recipient (event_id, recipient_user_id)`) levels so RabbitMQ redeliveries never create duplicate user notifications.
