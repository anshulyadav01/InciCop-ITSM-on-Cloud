# RabbitMQ Events & Messaging Topology

## Exchange, Queues, and Dead-Lettering

| Component | Name | Type / Details |
| --- | --- | --- |
| Primary Exchange | `incicop.events.exchange` | Durable `TopicExchange` |
| Dead-Letter Exchange | `incicop.events.dlx` | Durable `DirectExchange` |
| Dead-Letter Queue | `incicop.notifications.dlq` | Durable queue bound with routing key `dead-letter` |
| Assigned Queue | `incicop.notifications.incident-assigned.queue` | Routing key `incident.assigned`, DLX `incicop.events.dlx` |
| Resolved Queue | `incicop.notifications.incident-resolved.queue` | Routing key `incident.resolved`, DLX `incicop.events.dlx` |

## Retry & Idempotency Strategy

- **Spring AMQP Consumer Retry**: Enabled (`max-attempts: 3`, `initial-interval: 1000ms`, `multiplier: 2.0`), with `default-requeue-rejected: false` so messages exhausting retries move to `incicop.notifications.dlq` rather than looping indefinitely.
- **Cross-Service JSON Deserialization**: `notification-service` configures `TypePrecedence.INFERRED` on `DefaultJackson2JavaTypeMapper`, allowing deserialization directly into consumer record types without coupling Java package names.
- **Idempotency**: Each event carries a unique `eventId` (UUID). `notification_db.notifications` enforces `UNIQUE (event_id, recipient_user_id)` alongside an application-level existence check.

## Event Contracts

### 1. `IncidentAssignedEvent` (`incident.assigned`)

```json
{
  "eventId": "c7a6e0b8-5e2a-4c6e-8c92-3b6a19c7e411",
  "eventType": "INCIDENT_ASSIGNED",
  "incidentId": 12,
  "incidentTitle": "Checkout API returning 502",
  "priority": "CRITICAL",
  "reporterUserId": 5,
  "reporterName": "Alice Reporter",
  "assignedEngineerId": 2,
  "assignedEngineerName": "Bob Engineer",
  "occurredAt": "2026-12-09T02:10:00Z"
}
```

### 2. `IncidentResolvedEvent` (`incident.resolved`)

```json
{
  "eventId": "f219d2f1-82b1-4b92-a812-8b9f3c7e1204",
  "eventType": "INCIDENT_RESOLVED",
  "incidentId": 12,
  "incidentTitle": "Checkout API returning 502",
  "priority": "CRITICAL",
  "reporterUserId": 5,
  "assignedEngineerId": 2,
  "assignedEngineerName": "Bob Engineer",
  "resolutionComment": "Increased upstream keepalive timeout and verified 200 OK",
  "occurredAt": "2026-12-09T02:25:00Z"
}
```
