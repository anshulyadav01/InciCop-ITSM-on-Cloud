# `client.ts` (`frontend`)

- **Source Path**: [client.ts](file:///e:/InciCop/frontend/src/api/client.ts)
- **Purpose**: Shared Axios HTTP client configuring API Gateway base URL, JWT Authorization header injection, and graceful session-expiry handling.

## Key Behavior
- Reads `VITE_API_BASE_URL` (default `http://localhost:8080`).
- Request interceptor attaches `Authorization: Bearer <token>` from `localStorage`.
- Response interceptor catches HTTP `401` on protected requests, clears stored credentials, and dispatches `incicop:auth-expired` for `AuthContext` to redirect to `/login`.
- `extractApiError(err)` normalizes backend `ErrorResponse` payloads and network errors for UI alerts.
