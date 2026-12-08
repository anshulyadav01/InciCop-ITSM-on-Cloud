# Local Setup Guide

## 1. Required Local Software

- **Java 21 JDK** (`java -version` should report 21.x)
- **Apache Maven 3.9+** (`mvn -version`)
- **Node.js 20+** and **npm** (`node -v`, `npm -v`)
- **MySQL 8.0+** listening on `localhost:3306`
- **RabbitMQ 3.12+** listening on `localhost:5672`

## 2. Database Initialization

Start MySQL 8 and verify connectivity. Each service automatically creates its schema (`createDatabaseIfNotExist=true`) and runs Flyway migrations on boot. To create databases explicitly:

```sql
CREATE DATABASE IF NOT EXISTS identity_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS incident_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

## 3. RabbitMQ Startup

Start the RabbitMQ service and verify port `5672` (AMQP) and optionally `15672` (Management plugin: `rabbitmq-plugins enable rabbitmq_management`).

## 4. Environment Variables (PowerShell)

Set the shared variables in each terminal (or load from a local untracked `.env` file based on `.env.example`):

```powershell
$env:MYSQL_HOST="localhost"
$env:MYSQL_PORT="3306"
$env:MYSQL_USERNAME="root"
$env:MYSQL_PASSWORD="<your-mysql-password>"
$env:RABBITMQ_HOST="localhost"
$env:RABBITMQ_PORT="5672"
$env:RABBITMQ_USERNAME="guest"
$env:RABBITMQ_PASSWORD="guest"
$env:JWT_SECRET="replace-with-a-strong-32-char-minimum-local-dev-secret-key"
```

Optional initial admin seed (for the `identity-service` terminal):
```powershell
$env:BOOTSTRAP_ADMIN_NAME="System Admin"
$env:BOOTSTRAP_ADMIN_EMAIL="admin@incicop.local"
$env:BOOTSTRAP_ADMIN_PASSWORD="<choose-admin-password>"
```

## 5. Start the Microservices & Gateway

From `E:\InciCop`:

```powershell
# Terminal 1 — Identity Service (8081)
mvn -pl identity-service spring-boot:run

# Terminal 2 — Incident Service (8082)
mvn -pl incident-service spring-boot:run

# Terminal 3 — Notification Service (8083)
mvn -pl notification-service spring-boot:run

# Terminal 4 — API Gateway (8080)
mvn -pl api-gateway spring-boot:run
```

## 6. Start the React Frontend

```powershell
cd E:\InciCop\frontend
npm install
npm run dev
```

Access the application at `http://localhost:5173`.
