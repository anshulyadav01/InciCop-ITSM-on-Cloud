# Microservices Communication

## Synchronous vs Asynchronous Boundaries

InciCop intentionally separates synchronous request/response paths from asynchronous side effects:

1. **Synchronous HTTP/REST (via API Gateway)**
   - Client (`frontend`) -> `api-gateway` (`:8080`) -> target microservice (`identity-service :8081`, `incident-service :8082`, `notification-service :8083`).
   - Microservices do **not** make synchronous REST calls to each other during incident requests.
   - User identity (`userId`, `email`, `fullName`, `role`) is carried inside the signed JWT and verified locally by each service.

2. **Asynchronous Messaging (via RabbitMQ)**
   - `incident-service` emits domain events after MySQL commit (`TransactionSynchronization.afterCommit()`).
   - `notification-service` consumes those events independently to persist in-app notifications.
   - If `notification-service` or RabbitMQ experiences temporary downtime, incident creation, assignment, and resolution continue to succeed without blocking users or engineers.

```mermaid
sequenceDiagram
    actor Eng as Engineer
    participant GW as API Gateway (:8080)
    participant INC as Incident Service (:8082)
    participant DB as incident_db
    participant RMQ as RabbitMQ
    participant NOTIF as Notification Service (:8083)
    participant NDB as notification_db

    Eng->>GW: POST /api/incidents/12/pickup (JWT)
    GW->>INC: Forward request + JWT
    INC->>DB: Atomic UPDATE WHERE status='OPEN' AND assigned_engineer_id IS NULL
    DB-->>INC: 1 row updated
    INC->>DB: INSERT incident_activities (INCIDENT_ASSIGNED)
    DB-->>INC: COMMIT
    INC-->>GW: 200 OK (IncidentDetailResponse)
    GW-->>Eng: 200 OK
    INC->>RMQ: Publish IncidentAssignedEvent (routingKey: incident.assigned)
    RMQ->>NOTIF: Deliver message
    NOTIF->>NDB: Idempotent INSERT notifications (reporter + engineer)
```
