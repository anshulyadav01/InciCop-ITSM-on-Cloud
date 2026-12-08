# InciCop — Incident Reporting and Resolution Platform
### Your ITSM Platform now on Cloud.

InciCop is a full-stack microservices-based incident reporting and resolution platform built with **Java 21, Spring Boot 3.3, Spring Cloud Gateway, Spring Security (JWT), MySQL 8, Flyway, RabbitMQ, and React + TypeScript (Vite)**.

It implements a clean, focused incident workflow between **Reporters (`USER`)**, **Engineers (`ENGINEER`)**, and optional **Administrators (`ADMIN`)**—without bloated ITSM complexity—and is structured cleanly for future containerization and cloud deployment.

---

## Features

- **Role-Based Access Control (`USER`, `ENGINEER`, `ADMIN`)** enforced at the backend using stateless HMAC-SHA256 JWTs and BCrypt password hashing (`strength = 12`).
- **Incident Reporting (`USER`)**: Create incidents with title, description, priority (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), and mandatory initial comment. New tickets start as `OPEN` and unassigned.
- **Atomic Queue Pickup (`ENGINEER`)**: View unassigned incidents and pick up tickets safely via an atomic SQL conditional update (`WHERE status = 'OPEN' AND assigned_engineer_id IS NULL`), preventing concurrent double-assignment (`409 Conflict`).
- **Strict State Machine**: Enforces `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED` in backend business logic, rejecting invalid transitions and requiring a non-empty resolution comment.
- **Chronological Comments & Activity Audit Trail**: Tracks every creation, assignment, status change, comment, and resolution event.
- **Asynchronous Notifications (RabbitMQ)**: `incident-service` publishes `IncidentAssignedEvent` and `IncidentResolvedEvent` after transaction commit; `notification-service` consumes them with retry + dead-letter queue (`DLQ`) support and idempotent persistence.
- **Unified SaaS Frontend**: Responsive React + TypeScript application routing all API calls through Spring Cloud Gateway (`http://localhost:8080`).

---

## Technology Stack

| Layer | Technology |
| --- | --- |
| Backend Runtime | Java 21, Spring Boot 3.3.6, Maven |
| Security | Spring Security, BCrypt, JJWT 0.12.6 (HS256 JWT) |
| API Gateway | Spring Cloud Gateway (WebFlux / Netty) |
| Persistence | Spring Data JPA, Hibernate, MySQL 8, Flyway |
| Messaging | RabbitMQ (Spring AMQP, Topic Exchange, DLX/DLQ) |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 (MySQL mode) |
| Frontend | React 18, TypeScript, Vite, React Router 6, Axios, Lucide Icons |

---

## Architecture Diagram

```mermaid
flowchart LR
    UI["React + TypeScript SPA<br/>(localhost:5173)"] -->|REST + JWT| GW["API Gateway<br/>Spring Cloud Gateway<br/>(localhost:8080)"]

    GW -->|/api/auth/**<br/>/api/users/**| ID["Identity Service<br/>(localhost:8081)"]
    GW -->|/api/incidents/**| INC["Incident Service<br/>(localhost:8082)"]
    GW -->|/api/notifications/**| NOTIF["Notification Service<br/>(localhost:8083)"]

    ID --> IDDB[("MySQL: identity_db")]
    INC --> INCDB[("MySQL: incident_db")]
    NOTIF --> NOTIFDB[("MySQL: notification_db")]

    INC -->|Publish Events<br/>afterCommit| RMQ(("RabbitMQ<br/>incicop.events.exchange"))
    RMQ -->|Consume + Retry + DLQ| NOTIF
```

---

## Microservice Responsibilities

| Component | Port | Database | Responsibilities |
| --- | --- | --- | --- |
| `api-gateway` | `8080` | None | Single entry point, path-based routing, centralized CORS |
| `identity-service` | `8081` | `identity_db` | User registration, login, BCrypt hashing, JWT issuance, profile & engineer listing, admin user creation |
| `incident-service` | `8082` | `incident_db` | Incident creation, filtering, stats, atomic pickup/assignment, lifecycle state machine, comments, activity log, RabbitMQ event publishing |
| `notification-service` | `8083` | `notification_db` | RabbitMQ event consumption, idempotent in-app notifications, unread counts, mark-as-read APIs |
| `frontend` | `5173` | — | Role-aware dashboards (`USER`, `ENGINEER`, `ADMIN`), ticket detail/timeline, notifications center, profile |

---

## Repository Structure

```text
InciCop/
├── pom.xml                        # Maven multi-module parent (Java 21, Spring Boot 3.3.6)
├── .env.example                   # Environment variable template
├── .gitignore                     # Git ignore rules (secrets, build outputs, IDE files)
├── api-gateway/                   # Spring Cloud Gateway (port 8080)
├── identity-service/              # Auth & user service (port 8081, identity_db)
├── incident-service/              # Incident lifecycle service (port 8082, incident_db)
├── notification-service/          # RabbitMQ consumer & notifications (port 8083, notification_db)
├── frontend/                      # React + TypeScript + Vite SPA (port 5173)
└── docs/                          # Technical documentation & file-by-file reference
```

---

## Prerequisites

- **Java 21** (JDK 21+)
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm**
- **MySQL 8.0+** running locally on port `3306`
- **RabbitMQ 3.12+** running locally on port `5672` (Management UI on `15672`)

---

## Database Setup (MySQL 8)

Each microservice owns its own logical database (`identity_db`, `incident_db`, `notification_db`) and runs Flyway migrations automatically on startup (`spring.datasource.url` includes `createDatabaseIfNotExist=true`).

If your MySQL user does not have `CREATE DATABASE` privileges, create the schemas manually once:

```sql
CREATE DATABASE IF NOT EXISTS identity_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS incident_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

See [DATABASE_DESIGN.md](file:///e:/InciCop/docs/DATABASE_DESIGN.md) for table schemas, indexes, and Flyway migration details.

---

## RabbitMQ Setup

Ensure RabbitMQ Server is installed and running on `localhost:5672` with valid credentials (default local dev: `guest` / `guest`).

Exchanges, queues, bindings, and dead-letter queues (`incicop.events.exchange`, `incicop.events.dlx`, `incicop.notifications.dlq`) are declared automatically by Spring AMQP on startup.

See [RABBITMQ_EVENTS.md](file:///e:/InciCop/docs/RABBITMQ_EVENTS.md) for full event contracts and retry/DLQ topology.

---

## Environment Configuration

Copy `.env.example` and export the environment variables in your shell before starting the services (never commit real `.env` secrets):

```powershell
Copy-Item .env.example .env
```

Key environment variables:
- `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USERNAME`, `MYSQL_PASSWORD`
- `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD`
- `JWT_SECRET` (must be identical across `identity-service`, `incident-service`, and `notification-service`; minimum 32 characters)
- `BOOTSTRAP_ADMIN_EMAIL` & `BOOTSTRAP_ADMIN_PASSWORD` (optional first-run admin seed)
- `VITE_API_BASE_URL` (defaults to `http://localhost:8080`)

---

## Running Locally

### 1. Start Backend Services

Run each service in a separate terminal from `E:\InciCop` after setting environment variables:

```powershell
# Terminal 1: Identity Service (8081)
mvn -pl identity-service spring-boot:run

# Terminal 2: Incident Service (8082)
mvn -pl incident-service spring-boot:run

# Terminal 3: Notification Service (8083)
mvn -pl notification-service spring-boot:run

# Terminal 4: API Gateway (8080)
mvn -pl api-gateway spring-boot:run
```

### 2. Start Frontend

```powershell
cd frontend
npm install
npm run dev
```

### Application URLs & Ports

| Service | URL |
| --- | --- |
| Frontend SPA | `http://localhost:5173` |
| API Gateway | `http://localhost:8080` |
| Identity Service | `http://localhost:8081` |
| Incident Service | `http://localhost:8082` |
| Notification Service | `http://localhost:8083` |
| RabbitMQ Management | `http://localhost:15672` |

---

## Demo User & Engineer Account Creation

1. **Bootstrap an Admin (optional, recommended on first run):**
   Set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` before starting `identity-service`. An `ADMIN` account is created automatically if none exists.
2. **Create an Engineer:**
   Log in to the frontend as the `ADMIN` user, open the **Users & Engineers** tab, and create an account with role `ENGINEER` (or call `POST /api/users` with the admin JWT).
3. **Register a User (Reporter):**
   Open `http://localhost:5173/register` and create a `USER` account (or call `POST /api/auth/register`).

---

## API Overview

All frontend requests go through the API Gateway (`http://localhost:8080`):
- `POST /api/auth/register`, `POST /api/auth/login`
- `GET /api/users/me`, `GET /api/users/engineers`, `GET/POST /api/users`, `PATCH /api/users/{id}/role`
- `POST/GET /api/incidents`, `GET /api/incidents/stats`, `GET /api/incidents/{id}`
- `POST /api/incidents/{id}/pickup`, `POST /api/incidents/{id}/assign`
- `PATCH /api/incidents/{id}/status`, `POST /api/incidents/{id}/resolve`
- `POST/GET /api/incidents/{id}/comments`, `GET /api/incidents/{id}/activities`
- `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`

Full request/response contracts are documented in [API_DOCUMENTATION.md](file:///e:/InciCop/docs/API_DOCUMENTATION.md).

---

## Testing

```powershell
# Run all backend unit and integration tests
mvn test

# Verify frontend TypeScript compilation and Vite production bundle
cd frontend
npm run build
```

See [TESTING_GUIDE.md](file:///e:/InciCop/docs/TESTING_GUIDE.md) for details.

---

## Documentation Index

- [Architecture](file:///e:/InciCop/docs/ARCHITECTURE.md)
- [System Design](file:///e:/InciCop/docs/SYSTEM_DESIGN.md)
- [Database Design](file:///e:/InciCop/docs/DATABASE_DESIGN.md)
- [API Documentation](file:///e:/InciCop/docs/API_DOCUMENTATION.md)
- [Incident Lifecycle](file:///e:/InciCop/docs/INCIDENT_LIFECYCLE.md)
- [Microservices Communication](file:///e:/InciCop/docs/MICROSERVICES_COMMUNICATION.md)
- [RabbitMQ Events](file:///e:/InciCop/docs/RABBITMQ_EVENTS.md)
- [Authentication & Authorization](file:///e:/InciCop/docs/AUTHENTICATION_AND_AUTHORIZATION.md)
- [Local Setup](file:///e:/InciCop/docs/LOCAL_SETUP.md)
- [Startup Documentation](file:///e:/InciCop/docs/STARTUP_DOCUMENTATION.md)
- [Testing Guide](file:///e:/InciCop/docs/TESTING_GUIDE.md)
- [Troubleshooting](file:///e:/InciCop/docs/TROUBLESHOOTING.md)
- [File Documentation](file:///e:/InciCop/docs/FILE_DOCUMENTATION.md)
- [Interview Preparation](file:///e:/InciCop/docs/INTERVIEW_PREPARATION.md)
- [Project Status](file:///e:/InciCop/docs/PROJECT_STATUS.md)
