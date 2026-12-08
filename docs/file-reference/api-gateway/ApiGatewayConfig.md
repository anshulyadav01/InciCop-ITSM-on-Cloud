# `api-gateway/src/main/resources/application.yml`

- **Source Path**: [application.yml](file:///e:/InciCop/api-gateway/src/main/resources/application.yml)
- **Purpose**: Configures Spring Cloud Gateway routing predicates, downstream service URIs, and centralized CORS for the React frontend.

## Routes
- `/api/auth/**` &rarr; `${IDENTITY_SERVICE_URL:http://localhost:8081}`
- `/api/users/**` &rarr; `${IDENTITY_SERVICE_URL:http://localhost:8081}`
- `/api/incidents/**` &rarr; `${INCIDENT_SERVICE_URL:http://localhost:8082}`
- `/api/notifications/**` &rarr; `${NOTIFICATION_SERVICE_URL:http://localhost:8083}`

## Safe Modifications
- Update `FRONTEND_ORIGIN` or downstream `*_SERVICE_URL` environment variables when deploying to containerized or cloud environments.
