# Project Status

## Completed Work

- **Root & Configuration**: Multi-module Maven `pom.xml` (Java 21, Spring Boot 3.3.6, Spring Cloud 2023.0.3), `.gitignore`, `.env.example`.
- **Identity Service (`identity-service`, `:8081`)**: Registration, login, BCrypt hashing, HS256 JWT issuance, user profile, engineer listing, admin user creation/role updates, Flyway `V1__init_identity_schema.sql`, unit and integration tests.
- **Incident Service (`incident-service`, `:8082`)**: Incident creation, scoped listing & filtering, stats, atomic conditional pickup/assignment, status transition state machine, mandatory resolution comment, chronological comments & activity history, RabbitMQ after-commit event publisher, Flyway `V1__init_incident_schema.sql`, unit and integration tests.
- **Notification Service (`notification-service`, `:8083`)**: RabbitMQ topic/DLX/DLQ topology, retry configuration, idempotent consumers for `IncidentAssignedEvent` and `IncidentResolvedEvent`, REST API for notifications & read state, Flyway `V1__init_notification_schema.sql`, unit and integration tests.
- **API Gateway (`api-gateway`, `:8080`)**: Spring Cloud Gateway routing for `/api/auth/**`, `/api/users/**`, `/api/incidents/**`, `/api/notifications/**`, global CORS configuration, route test.
- **Frontend (`frontend`, `:5173`)**: React + TypeScript + Vite SPA with Axios gateway client, expired JWT handling, `UserDashboard`, `EngineerDashboard`, `AdminDashboard`, `CreateIncidentPage`, `IncidentDetailPage`, `NotificationsPage`, `ProfilePage`.
- **Documentation**: `README.md`, `docs/` technical guides, and `docs/file-reference/` per-file references.

## Automated Test & Verification Results

- **Backend Native Java 21 Suite (`mvn clean test` on Java `21.0.13.1`)**: **20/20 passed**
  - `identity-service`: 7 passed, 0 failed
  - `incident-service`: 8 passed, 0 failed
  - `notification-service`: 4 passed, 0 failed
  - `api-gateway`: 1 passed, 0 failed
- **Frontend TypeScript & Vite Build (`npm.cmd run build`)**: **Passed** (`tsc -b && vite build`).
- **Live End-to-End Integration Suite** (running `identity-service`, `incident-service`, `notification-service`, `api-gateway`, `frontend` against **MySQL 8.0.27** and **RabbitMQ 4.4.1**): **All 22 assertions passed**, including:
  - Registration/login without `passwordHash` exposure
  - Admin engineer creation & RBAC `403` enforcement
  - Incident creation (`OPEN`, unassigned) & cross-user `403` isolation
  - Parallel concurrent pickup race producing exact `200 OK` and `409 Conflict`
  - State machine rejection (`ASSIGNED -> RESOLVED` `409`, `RESOLVED -> IN_PROGRESS` `409`, blank resolution comment `400`)
  - Live RabbitMQ delivery of `INCIDENT_ASSIGNED` and `INCIDENT_RESOLVED` notifications and mark-all-read

## Remaining Step

- Authenticate GitHub and push `main` to the `InciCop` repository.
