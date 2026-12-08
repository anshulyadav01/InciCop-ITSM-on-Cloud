# File-by-File Documentation

This document catalogs every meaningful source and configuration file across InciCop. Dedicated deep-dive references for key files live in [file-reference/](file:///e:/InciCop/docs/file-reference/).

---

## Root Files

### `.gitignore`
- **Path**: `e:\InciCop\.gitignore`
- **Purpose**: Prevents committing secrets (`.env`, keys), Maven `target/`, Node `node_modules/`, Vite `dist/`, IDE files, and logs.
- **Safe to modify**: Add additional local tool patterns if needed; never remove `.env` or `target/`/`node_modules/`.

### `.env.example`
- **Path**: `e:\InciCop\.env.example`
- **Purpose**: Template documenting all required and optional environment variables (`MYSQL_*`, `RABBITMQ_*`, `JWT_*`, `BOOTSTRAP_ADMIN_*`, service ports/URLs, `VITE_API_BASE_URL`).
- **Safe to modify**: Add new environment variables here when introducing new configuration keys; never insert real secrets.

### `pom.xml`
- **Path**: `e:\InciCop\pom.xml`
- **Purpose**: Maven parent POM managing Spring Boot `3.3.6`, Spring Cloud `2023.0.3`, JJWT `0.12.6`, Java `21`, and the four modules (`identity-service`, `incident-service`, `notification-service`, `api-gateway`).
- **Safe to modify**: Dependency version upgrades; keep `<java.version>` and Spring Cloud BOM aligned with Spring Boot.

---

## Identity Service (`identity-service/`)

- `identity-service/pom.xml` — Maven dependencies (Web, Security, Data JPA, Validation, Actuator, Flyway, MySQL Driver, JJWT, H2 test).
- `identity-service/src/main/resources/application.yml` — Configures port `8081`, `identity_db` datasource, Flyway, JWT properties, and optional admin bootstrap.
- `identity-service/src/main/resources/db/migration/V1__init_identity_schema.sql` — Creates `users` table with unique email constraint and indexes on `role` and `active`.
- `identity-service/src/main/java/com/incicop/identity/IdentityServiceApplication.java` — Spring Boot entrypoint with `@ConfigurationPropertiesScan`.
- `identity-service/src/main/java/com/incicop/identity/entity/Role.java` — Enum `USER`, `ENGINEER`, `ADMIN`.
- `identity-service/src/main/java/com/incicop/identity/entity/User.java` — JPA entity mapping `users` with `@PrePersist`/`@PreUpdate` timestamps.
- `identity-service/src/main/java/com/incicop/identity/repository/UserRepository.java` — Spring Data JPA queries (`findByEmailIgnoreCase`, `findByRoleAndActiveTrueOrderByFullNameAsc`).
- `identity-service/src/main/java/com/incicop/identity/dto/*` — `RegisterRequest`, `LoginRequest`, `CreateUserRequest`, `UpdateRoleRequest`, `UserResponse` (excludes `passwordHash`), `AuthResponse`, `ErrorResponse`.
- `identity-service/src/main/java/com/incicop/identity/security/JwtTokenProvider.java` — Generates and validates HS256 JWT tokens. See [JwtTokenProvider.md](file:///e:/InciCop/docs/file-reference/identity-service/JwtTokenProvider.md).
- `identity-service/src/main/java/com/incicop/identity/security/JwtAuthenticationFilter.java` — Extracts `Bearer` JWT and sets `SecurityContextHolder`.
- `identity-service/src/main/java/com/incicop/identity/security/AuthenticatedUser.java` — Immutable principal record `(userId, email, fullName, role)`.
- `identity-service/src/main/java/com/incicop/identity/config/SecurityConfig.java` — Stateless security chain, `BCryptPasswordEncoder(12)`, JSON 401/403 handlers.
- `identity-service/src/main/java/com/incicop/identity/config/JwtProperties.java` — Binds `app.jwt.*`.
- `identity-service/src/main/java/com/incicop/identity/config/BootstrapAdminRunner.java` — Optional env-driven initial `ADMIN` creation.
- `identity-service/src/main/java/com/incicop/identity/service/AuthService.java` — Registration (`USER` role, BCrypt hash) and login verification.
- `identity-service/src/main/java/com/incicop/identity/service/UserService.java` — Profile retrieval, engineer listing, admin user creation & role updates.
- `identity-service/src/main/java/com/incicop/identity/controller/AuthController.java` — `/api/auth/register` and `/api/auth/login`.
- `identity-service/src/main/java/com/incicop/identity/controller/UserController.java` — `/api/users/*` endpoints protected by role checks.
- `identity-service/src/main/java/com/incicop/identity/exception/*` — `GlobalExceptionHandler` and domain exceptions (`ConflictException`, `ResourceNotFoundException`, `UnauthorizedException`).

---

## Incident Service (`incident-service/`)

- `incident-service/pom.xml` — Maven dependencies (Web, Security, Data JPA, Validation, AMQP, Actuator, Flyway, MySQL, JJWT, H2 test).
- `incident-service/src/main/resources/application.yml` — Configures port `8082`, `incident_db`, Flyway, RabbitMQ exchange/routing keys, JWT secret.
- `incident-service/src/main/resources/db/migration/V1__init_incident_schema.sql` — Creates `incidents`, `incident_comments`, `incident_activities` with indexes.
- `incident-service/src/main/java/com/incicop/incident/entity/*` — `Incident`, `IncidentComment`, `IncidentActivity`, enums `Role`, `Priority`, `IncidentStatus`, `ActivityType`.
- `incident-service/src/main/java/com/incicop/incident/repository/IncidentRepository.java` — Contains atomic conditional `claimUnassignedIncident(...)` query, `JpaSpecificationExecutor`, and stats count queries. See [IncidentRepository.md](file:///e:/InciCop/docs/file-reference/incident-service/IncidentRepository.md).
- `incident-service/src/main/java/com/incicop/incident/repository/IncidentCommentRepository.java` & `IncidentActivityRepository.java` — Chronological queries ordered by `createdAt ASC, id ASC`.
- `incident-service/src/main/java/com/incicop/incident/dto/*` — Request/response records (`CreateIncidentRequest`, `AssignIncidentRequest`, `UpdateStatusRequest`, `ResolveIncidentRequest`, `AddCommentRequest`, `IncidentResponse`, `IncidentDetailResponse`, `CommentResponse`, `ActivityResponse`, `IncidentStatsResponse`, `PagedResponse`, `ErrorResponse`).
- `incident-service/src/main/java/com/incicop/incident/event/*` — `IncidentAssignedEvent`, `IncidentResolvedEvent`, and `IncidentEventPublisher` (after-commit RabbitMQ publisher).
- `incident-service/src/main/java/com/incicop/incident/config/RabbitMQConfig.java` — Declares `TopicExchange` and Jackson message converter.
- `incident-service/src/main/java/com/incicop/incident/service/IncidentService.java` — Core business rules, state machine, concurrency-safe pickup, comments, activities, stats. See [IncidentService.md](file:///e:/InciCop/docs/file-reference/incident-service/IncidentService.md).
- `incident-service/src/main/java/com/incicop/incident/controller/IncidentController.java` — REST endpoints under `/api/incidents/**`.
- `incident-service/src/main/java/com/incicop/incident/security/*` & `exception/*` — Local stateless JWT validation and global error handling.

---

## Notification Service (`notification-service/`)

- `notification-service/pom.xml` — Maven dependencies (Web, Security, Data JPA, AMQP, Flyway, MySQL, JJWT, H2 test).
- `notification-service/src/main/resources/application.yml` — Configures port `8083`, `notification_db`, Flyway, RabbitMQ listener retries & DLQ properties.
- `notification-service/src/main/resources/db/migration/V1__init_notification_schema.sql` — Creates `notifications` table with idempotency unique key `uk_notifications_event_recipient`.
- `notification-service/src/main/java/com/incicop/notification/config/RabbitMQConfig.java` — Declares topic exchange, DLX/DLQ, bindings, and `INFERRED` Jackson converter. See [RabbitMQConfig.md](file:///e:/InciCop/docs/file-reference/notification-service/RabbitMQConfig.md).
- `notification-service/src/main/java/com/incicop/notification/event/IncidentEventListener.java` — `@RabbitListener` handlers for assigned & resolved events.
- `notification-service/src/main/java/com/incicop/notification/service/NotificationService.java` — Idempotent notification creation, user notification retrieval, mark-as-read authorization.
- `notification-service/src/main/java/com/incicop/notification/controller/NotificationController.java` — REST endpoints under `/api/notifications/**`.

---

## API Gateway (`api-gateway/`)

- `api-gateway/pom.xml` — Spring Cloud Gateway (WebFlux) & Actuator.
- `api-gateway/src/main/resources/application.yml` — Routes `/api/auth/**`, `/api/users/**`, `/api/incidents/**`, `/api/notifications/**` and configures global CORS. See [ApiGatewayConfig.md](file:///e:/InciCop/docs/file-reference/api-gateway/ApiGatewayConfig.md).
- `api-gateway/src/main/java/com/incicop/gateway/ApiGatewayApplication.java` — Gateway entry point.

---

## Frontend (`frontend/`)

- `frontend/package.json`, `vite.config.ts`, `tsconfig.json`, `index.html`, `src/vite-env.d.ts`, `.env.example` — Vite + React 18 + TypeScript setup.
- `frontend/src/types/index.ts` — TypeScript interfaces matching backend DTOs.
- `frontend/src/api/client.ts` — Shared Axios client targeting API Gateway with JWT request interceptor and `401` expiry handler. See [apiClient.md](file:///e:/InciCop/docs/file-reference/frontend/apiClient.md).
- `frontend/src/api/authApi.ts`, `userApi.ts`, `incidentApi.ts`, `notificationApi.ts` — Typed endpoint modules.
- `frontend/src/context/AuthContext.tsx` — Authentication state, profile refresh, and session expiry listener.
- `frontend/src/components/*` — `AppLayout`, `ProtectedRoute`, `StatusBadge`, `PriorityBadge`, `StatCard`.
- `frontend/src/pages/*` — `LoginPage`, `RegisterPage`, `DashboardPage`, `UserDashboard`, `EngineerDashboard`, `AdminDashboard`, `CreateIncidentPage`, `IncidentDetailPage`, `NotificationsPage`, `ProfilePage`.
- `frontend/src/styles/global.css` — Consistent responsive SaaS design system CSS.

---

## Documentation (`docs/` & `README.md`)

- `README.md` — Project overview, architecture diagram, setup, API summary, and testing guide.
- `docs/STARTUP_DOCUMENTATION.md` — Ordered startup table with ports, URLs, and PowerShell commands.
- `docs/*.md` — Architecture, system design, database design, API docs, lifecycle rules, RabbitMQ events, auth, local setup, testing, troubleshooting, interview prep, and project status.
- `docs/file-reference/**/*.md` — Dedicated deep-dive references for core files.
