# `JwtTokenProvider.java`

- **Source Path**: [JwtTokenProvider.java](file:///e:/InciCop/identity-service/src/main/java/com/incicop/identity/security/JwtTokenProvider.java)
- **Purpose**: Issues and validates HMAC-SHA256 JWT tokens for authenticated users in `identity-service`.

## Key Methods
- `generateToken(User user)`: Embeds `sub` (user ID), `userId`, `email`, `fullName`, and `role` claims signed with `JWT_SECRET`.
- `parseToken(String token)`: Verifies signature and expiration, returning an `AuthenticatedUser` record.
- `validateToken(String token)`: Safely catches `JwtException` / `IllegalArgumentException` and returns boolean validity.

## Dependencies
- `JwtProperties` (`app.jwt.secret`, `app.jwt.expiration-ms`)
- `User`, `Role`, `AuthenticatedUser`

## Safe Modifications
- Add non-sensitive claims (never add password hashes or secrets).
- Keep claim names synchronized with `JwtTokenProvider` in `incident-service` and `notification-service`.
