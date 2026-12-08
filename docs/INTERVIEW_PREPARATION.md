# Interview Preparation Guide — InciCop

## Elevator Pitch
InciCop is a full-stack incident reporting and resolution platform built with three domain Spring Boot microservices (`identity-service`, `incident-service`, `notification-service`), a Spring Cloud Gateway entry point, MySQL 8 with Flyway database-per-service isolation, RabbitMQ asynchronous messaging, and a React + TypeScript frontend.

## Key Engineering Highlights & Talking Points

### 1. Preventing Concurrent Incident Double-Pickup
- **Problem**: Two engineers click **Pick Up** on the same `OPEN` incident simultaneously.
- **Solution**: Instead of reading the entity and modifying it in Java memory, `IncidentRepository.claimUnassignedIncident` executes an atomic SQL `UPDATE ... WHERE id = :id AND status = 'OPEN' AND assigned_engineer_id IS NULL`. InnoDB's row-level write lock serializes concurrent updates; only one caller gets `1` affected row (`200 OK`), while the second gets `0` affected rows and receives `409 Conflict`.

### 2. Stateless JWT Verification Without Inter-Service Auth Calls
- `identity-service` signs HS256 JWTs containing `userId`, `email`, `fullName`, and `role`.
- `incident-service` and `notification-service` verify JWT signatures locally with the shared secret, avoiding synchronous HTTP bottlenecks or cascading failures to `identity-service` on every request.

### 3. Transactional Messaging & Idempotency
- **After-Commit Publishing**: `IncidentEventPublisher` uses `TransactionSynchronizationManager` `afterCommit()` so RabbitMQ events are emitted only after MySQL commits.
- **Idempotent Consumers**: `notification_db.notifications` enforces `UNIQUE (event_id, recipient_user_id)` plus an existence check, preventing duplicate notifications on redelivery.
- **Retry + DLQ**: Spring AMQP retries transient failures 3 times with backoff, then routes unrecoverable messages to `incicop.notifications.dlq` via `incicop.events.dlx`.

### 4. Backend-Enforced State Machine & Authorization
- Valid transitions (`OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED`) are validated in `IncidentService` regardless of frontend UI controls.
- Ownership and assignment checks block unauthorized reads, status transitions, and comments with `403 Forbidden`.
