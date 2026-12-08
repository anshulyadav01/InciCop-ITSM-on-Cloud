# Project Status

## Completed Work

- **Root & Configuration**: Multi-module Maven `pom.xml`, `.gitignore`, `.env.example`.
- **Identity Service (`identity-service`)**: Registration, login, BCrypt hashing, HS256 JWT issuance, user profile, engineer listing, admin user creation/role updates, Flyway `V1__init_identity_schema.sql`, unit and integration tests.
- **Incident Service (`incident-service`)**: Incident creation, scoped listing & filtering, stats, atomic conditional pickup/assignment, status transition state machine, mandatory resolution comment, chronological comments & activity history, RabbitMQ after-commit event publisher, Flyway `V1__init_incident_schema.sql`, unit and integration tests.
- **Notification Service (`notification-service`)**: RabbitMQ topic/DLX/DLQ topology, retry configuration, idempotent consumers for `IncidentAssignedEvent` and `IncidentResolvedEvent`, REST API for notifications & read state, Flyway `V1__init_notification_schema.sql`, unit and integration tests.
- **API Gateway (`api-gateway`)**: Spring Cloud Gateway routing for `/api/auth/**`, `/api/users/**`, `/api/incidents/**`, `/api/notifications/**`, global CORS configuration, route test.
- **Frontend (`frontend`)**: React + TypeScript + Vite SPA with Axios gateway client, expired JWT handling, `UserDashboard`, `EngineerDashboard`, `AdminDashboard`, `CreateIncidentPage`, `IncidentDetailPage`, `NotificationsPage`, `ProfilePage`.
- **Documentation**: `README.md` and `docs/` technical guides + file-by-file reference.

## Automated Test Results

- `mvn test` (executed with `-Dmaven.compiler.release=17` on local JDK 17 while `pom.xml` targets Java 21):
  - `identity-service`: Passed
  - `incident-service`: Passed
  - `notification-service`: Passed
  - `api-gateway`: Passed

## Pending / Requires Local Environment Setup

- Install **Java 21 JDK** (system currently has JDK 17 and JDK 20) to compile/run natively under Java 21 without compiler release override.
- Initialize/start **MySQL 8** locally on port `3306` (`mysql.exe` 8.0.27 binaries exist at `E:\MySQL\MySQL Server 8.0\bin`, no running service detected).
- Install/start **RabbitMQ** locally on port `5672` for live end-to-end messaging verification.
- Authenticate **GitHub** (`gh` or git SSH/PAT) and push repository `InciCop`.
