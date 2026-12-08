# Authentication and Authorization

## JWT Architecture

- **Issuer**: `identity-service` (`JwtTokenProvider`)
- **Algorithm**: HMAC-SHA256 (`HS256`) using `JWT_SECRET` (shared across `identity-service`, `incident-service`, and `notification-service`)
- **Default Expiration**: `86400000` ms (24 hours), configurable via `JWT_EXPIRATION_MS`
- **Password Hashing**: `BCryptPasswordEncoder` with strength `12`

### Token Claims

| Claim | Type | Description |
| --- | --- | --- |
| `sub` | String | User ID |
| `userId` | Long | Numeric user ID |
| `email` | String | Normalized lowercase user email |
| `fullName` | String | User display name |
| `role` | String | `USER`, `ENGINEER`, or `ADMIN` |
| `iat`, `exp` | NumericDate | Issued-at and expiration timestamps |

## Security Enforcement

1. **API Gateway**: Forwards `Authorization: Bearer <token>` unchanged to downstream microservices and handles CORS centrally.
2. **Per-Service Stateless Filter**: Every microservice (`identity-service`, `incident-service`, `notification-service`) validates the JWT signature and populates `SecurityContextHolder` with an `AuthenticatedUser` principal and `ROLE_<role>` authority.
3. **Method & Business-Rule Checks**:
   - `@PreAuthorize` guards admin and engineer user-management endpoints in `identity-service`.
   - `IncidentService` enforces reporter ownership, engineer assignment checks, and state-transition permissions on every call.
   - `NotificationService` enforces `recipientUserId == principal.userId()` before reading or updating notifications.
4. **Frontend Session Expiry Handling**: Axios response interceptor detects HTTP `401` on protected calls, clears `localStorage`, and dispatches `incicop:auth-expired` to redirect cleanly to `/login`.
