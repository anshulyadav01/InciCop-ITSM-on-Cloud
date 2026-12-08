# Database Design

InciCop uses **MySQL 8** with a **database-per-service** pattern. Each microservice manages its own Flyway migrations in `src/main/resources/db/migration/V1__*.sql`.

## Logical Schemas

1. `identity_db` — owned by `identity-service`
2. `incident_db` — owned by `incident-service`
3. `notification_db` — owned by `notification-service`

Cross-service references (such as `created_by_user_id`, `assigned_engineer_id`, `recipient_user_id`, `incident_id`) are stored as plain `BIGINT` identifiers rather than cross-schema foreign keys.

---

## Entity-Relationship Diagram

```mermaid
erDiagram
    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
        BOOLEAN active
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    INCIDENTS {
        BIGINT id PK
        VARCHAR title
        TEXT description
        VARCHAR priority
        VARCHAR status
        BIGINT created_by_user_id
        VARCHAR created_by_name
        BIGINT assigned_engineer_id
        VARCHAR assigned_engineer_name
        BIGINT version
        TIMESTAMP created_at
        TIMESTAMP updated_at
        TIMESTAMP resolved_at
    }

    INCIDENT_COMMENTS {
        BIGINT id PK
        BIGINT incident_id FK
        BIGINT author_user_id
        VARCHAR author_name
        VARCHAR author_role
        TEXT content
        TIMESTAMP created_at
    }

    INCIDENT_ACTIVITIES {
        BIGINT id PK
        BIGINT incident_id FK
        VARCHAR activity_type
        BIGINT actor_user_id
        VARCHAR actor_name
        VARCHAR actor_role
        VARCHAR description
        VARCHAR old_status
        VARCHAR new_status
        TIMESTAMP created_at
    }

    NOTIFICATIONS {
        BIGINT id PK
        VARCHAR event_id
        BIGINT recipient_user_id
        BIGINT incident_id
        VARCHAR type
        VARCHAR title
        VARCHAR message
        BOOLEAN is_read
        TIMESTAMP created_at
        TIMESTAMP read_at
    }

    INCIDENTS ||--o{ INCIDENT_COMMENTS : "has"
    INCIDENTS ||--o{ INCIDENT_ACTIVITIES : "records"
```

---

## Indexes & Constraints

### `identity_db.users`
- `PRIMARY KEY (id)`
- `CONSTRAINT uk_users_email UNIQUE (email)`
- `idx_users_role (role)`
- `idx_users_active (active)`

### `incident_db.incidents`
- `PRIMARY KEY (id)`
- `idx_incidents_status (status)`
- `idx_incidents_priority (priority)`
- `idx_incidents_created_by (created_by_user_id)`
- `idx_incidents_assigned_engineer (assigned_engineer_id)`
- `idx_incidents_created_at (created_at)`

### `incident_db.incident_comments` & `incident_db.incident_activities`
- `fk_comments_incident` / `fk_activities_incident` (`ON DELETE CASCADE`)
- Composite indexes `idx_comments_incident_created (incident_id, created_at)` and `idx_activities_incident_created (incident_id, created_at)` for fast chronological queries.

### `notification_db.notifications`
- `CONSTRAINT uk_notifications_event_recipient UNIQUE (event_id, recipient_user_id)` (idempotency guard)
- `idx_notifications_recipient_created (recipient_user_id, created_at)`
- `idx_notifications_recipient_read (recipient_user_id, is_read)`
