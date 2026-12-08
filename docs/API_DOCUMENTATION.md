# API Documentation

All client requests are routed through the **API Gateway** at `http://localhost:8080`.

Protected endpoints require header:
`Authorization: Bearer <accessToken>`

Standard error response format:
```json
{
  "timestamp": "2026-12-09T02:15:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "CONFLICT",
  "message": "Incident #12 is already assigned or no longer OPEN",
  "path": "/api/incidents/12/pickup",
  "fieldErrors": null
}
```

---

## 1. Authentication & Users (`/api/auth/**`, `/api/users/**`)

### `POST /api/auth/register` (Public)
Creates a new `USER` account and returns a JWT.
```json
{
  "fullName": "Alice Reporter",
  "email": "alice@company.com",
  "password": "StrongPassword123"
}
```
- `201 Created`: `AuthResponse` (`accessToken`, `tokenType`, `expiresInMs`, `user`)
- `409 Conflict`: Email already registered

### `POST /api/auth/login` (Public)
Authenticates credentials and returns a JWT.
```json
{
  "email": "alice@company.com",
  "password": "StrongPassword123"
}
```
- `200 OK`: `AuthResponse`
- `401 Unauthorized`: Invalid email/password or deactivated account

### `GET /api/users/me` (Authenticated)
Returns the authenticated user's profile (`UserResponse` without `passwordHash`).

### `GET /api/users/engineers` (`ENGINEER`, `ADMIN`)
Returns active accounts with role `ENGINEER`.

### `GET /api/users` (`ADMIN`)
Lists all users ordered by creation timestamp descending.

### `POST /api/users` (`ADMIN`)
Creates a `USER`, `ENGINEER`, or `ADMIN` account.
```json
{
  "fullName": "Bob Engineer",
  "email": "bob@company.com",
  "password": "EngineerPass123",
  "role": "ENGINEER"
}
```

### `PATCH /api/users/{id}/role` (`ADMIN`)
Updates a user's role (`{ "role": "ENGINEER" }`).

---

## 2. Incidents (`/api/incidents/**`)

### `POST /api/incidents` (`USER` only)
Creates a new incident with status `OPEN` and `assignedEngineerId = null`.
```json
{
  "title": "Checkout API returning 502",
  "description": "Production checkout fails under load",
  "priority": "CRITICAL",
  "initialComment": "Started at 10:15 UTC"
}
```
- `201 Created`: `IncidentDetailResponse` (`incident`, `comments`, `activities`)
- `403 Forbidden`: Non-`USER` roles

### `GET /api/incidents` (Authenticated)
Lists incidents with pagination and filters:
- Query params: `scope` (`mine`, `unassigned`, `assigned_to_me`, `all`), `status`, `priority`, `page` (default `0`), `size` (default `20`, max `100`)
- Authorization: `USER` may only use `mine`.

### `GET /api/incidents/stats` (Authenticated)
Returns role-scoped counts (`totalCount`, `openCount`, `assignedCount`, `inProgressCount`, `resolvedCount`).

### `GET /api/incidents/{id}` (Authenticated)
Returns `IncidentDetailResponse` (`incident`, chronological `comments`, chronological `activities`).
- `USER`: only own reported incidents
- `ENGINEER`: unassigned `OPEN` incidents or incidents assigned to self
- `ADMIN`: any incident

### `POST /api/incidents/{id}/pickup` (`ENGINEER`, `ADMIN`)
Atomically assigns an `OPEN` unassigned incident to the authenticated engineer (`OPEN -> ASSIGNED`).
- `200 OK`: Updated `IncidentDetailResponse`
- `409 Conflict`: Already picked up or not `OPEN`

### `POST /api/incidents/{id}/assign` (`ADMIN` only)
Atomically assigns an `OPEN` unassigned incident to `{ "engineerId": 2, "engineerName": "Bob Engineer" }`.

### `PATCH /api/incidents/{id}/status` (Assigned `ENGINEER` or `ADMIN`)
Transitions status according to the state machine (`ASSIGNED -> IN_PROGRESS`, or `IN_PROGRESS -> RESOLVED` with `comment`).
```json
{
  "status": "IN_PROGRESS",
  "comment": "Checking database connection pool"
}
```
- `409 Conflict`: Invalid transition (e.g., `OPEN -> RESOLVED`, `ASSIGNED -> RESOLVED`, `RESOLVED -> IN_PROGRESS`)

### `POST /api/incidents/{id}/resolve` (Assigned `ENGINEER` or `ADMIN`)
Resolves an `IN_PROGRESS` incident with a mandatory `resolutionComment`.
```json
{
  "resolutionComment": "Increased HikariCP pool size and verified healthy latency"
}
```

### `POST /api/incidents/{id}/comments` & `GET /api/incidents/{id}/comments`
Adds or retrieves chronological comments. Allowed for reporting `USER`, assigned `ENGINEER`, or `ADMIN`.

### `GET /api/incidents/{id}/activities`
Retrieves chronological audit trail entries (`INCIDENT_CREATED`, `INCIDENT_ASSIGNED`, `STATUS_CHANGED`, `COMMENT_ADDED`, `INCIDENT_RESOLVED`).

---

## 3. Notifications (`/api/notifications/**`)

### `GET /api/notifications` (Authenticated)
Returns `{ "items": [...], "unreadCount": 2 }` for the logged-in user.

### `GET /api/notifications/unread-count` (Authenticated)
Returns `{ "unreadCount": 2 }`.

### `PATCH /api/notifications/{id}/read` (Authenticated owner)
Marks a single notification as read (`403 Forbidden` if owned by another user).

### `PATCH /api/notifications/read-all` (Authenticated)
Marks all unread notifications for the logged-in user as read.
