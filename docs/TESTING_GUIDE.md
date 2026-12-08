# Testing Guide

## Backend Automated Tests (JUnit 5 + Mockito + Spring Boot Test)

Each backend module includes unit tests (using Mockito) and integration/slice tests (using `@SpringBootTest`, `MockMvc`, Flyway migrations, and H2 in `MODE=MySQL`).

Run all backend tests from the repository root:

```powershell
mvn test
```

Run tests for an individual module:

```powershell
mvn -pl identity-service test
mvn -pl incident-service test
mvn -pl notification-service test
mvn -pl api-gateway test
```

### What Backend Tests Verify

1. **Identity Service**:
   - User registration hashes passwords with BCrypt, defaults role to `USER`, rejects duplicate emails (`409`).
   - JWT generation and validation, tampered token rejection.
   - Password hashes are never serialized in API responses.
   - Role-based access (`USER` receives `403` on `/api/users/engineers`; `ADMIN` can create `ENGINEER` accounts).
2. **Incident Service**:
   - `ENGINEER` cannot create incidents (`403`).
   - `USER` creates incidents as `OPEN` with `assignedEngineerId = null` and initial comment.
   - Cross-user incident view is rejected (`403`).
   - Atomic pickup transitions `OPEN -> ASSIGNED`; concurrent/second pickup receives `409 Conflict`.
   - Invalid transitions (`OPEN -> RESOLVED`, `ASSIGNED -> RESOLVED`, `RESOLVED -> IN_PROGRESS`) are rejected (`409 Conflict`).
   - Mandatory resolution comment enforced (`400 Bad Request`).
   - Chronological comments and full activity history recorded; RabbitMQ events published.
3. **Notification Service**:
   - Assignment events generate notifications for both reporter and assigned engineer.
   - Resolution events generate notifications for reporter.
   - Duplicate `eventId` deliveries are safely ignored idempotently.
   - Cross-user notification mark-as-read rejected (`403`).
4. **API Gateway**:
   - Spring Cloud Gateway context loads and registers all four microservice routes.

## Frontend Verification

```powershell
cd frontend
npm run build
```

This runs strict TypeScript type-checking (`tsc -b`) and builds the production Vite bundle (`vite build`).
