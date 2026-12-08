# Architecture Overview

InciCop follows a clean **bounded-context microservices architecture** behind a single Spring Cloud Gateway entry point.

## High-Level Component Architecture

```mermaid
flowchart TB
    Client["Browser (React + TypeScript SPA :5173)"]
    Gateway["API Gateway (Spring Cloud Gateway :8080)"]

    subgraph Services["Domain Microservices"]
        Identity["Identity Service (:8081)"]
        Incident["Incident Service (:8082)"]
        Notification["Notification Service (:8083)"]
    end

    subgraph Data["Database-per-Service (MySQL 8)"]
        IdDB[("identity_db")]
        IncDB[("incident_db")]
        NotifDB[("notification_db")]
    end

    Broker(("RabbitMQ Broker :5672"))

    Client -->|HTTPS/HTTP REST + Bearer JWT| Gateway
    Gateway -->|/api/auth/**, /api/users/**| Identity
    Gateway -->|/api/incidents/**| Incident
    Gateway -->|/api/notifications/**| Notification

    Identity --> IdDB
    Incident --> IncDB
    Notification --> NotifDB

    Incident -->|Async Events| Broker
    Broker -->|Event Delivery + DLQ| Notification
```

## Architectural Principles

1. **Single Public Entry Point**: The React frontend communicates exclusively with `api-gateway` (`http://localhost:8080`), never calling downstream microservices directly.
2. **Database-per-Service Isolation**: `identity_db`, `incident_db`, and `notification_db` are logically separate schemas managed independently via Flyway. No service queries another service's tables, and there are no cross-database foreign keys.
3. **Stateless JWT Verification**: `identity-service` signs HS256 JWT tokens containing `userId`, `email`, `fullName`, and `role`. Downstream services (`incident-service`, `notification-service`) verify the token locally via shared `JWT_SECRET`, eliminating synchronous inter-service auth calls.
4. **Asynchronous Event-Driven Notifications**: Side effects like user/engineer notifications are decoupled through RabbitMQ topic exchange `incicop.events.exchange` and published strictly after database transaction commit.
5. **Backend-Enforced Security & State Rules**: Every ownership check, role restriction, atomic assignment lock, and state transition rule is enforced on the server regardless of frontend UI state.
