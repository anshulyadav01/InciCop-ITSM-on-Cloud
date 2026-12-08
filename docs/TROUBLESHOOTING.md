# Troubleshooting

## 1. MySQL Connection Refused or Unknown Database
- **Symptom**: `Communications link failure` on port `3306`.
- **Fix**: Verify MySQL 8 service is running and listening on `3306`. Confirm `MYSQL_USERNAME` and `MYSQL_PASSWORD` environment variables match your local MySQL instance.

## 2. Flyway Migration Checksum or Schema Error
- **Symptom**: `Validate failed` or `FlywayValidateException`.
- **Fix**: Never edit an already-applied `V1__*.sql` file against an existing database. For local dev resets, drop and recreate the schema or add a `V2__*.sql` migration.

## 3. RabbitMQ Authentication or Connection Error
- **Symptom**: `AmqpConnectException: Connection refused` on port `5672`.
- **Fix**: Start RabbitMQ Server locally and verify `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, and `RABBITMQ_PASSWORD`.

## 4. 401 Unauthorized Across Services Despite Valid Login
- **Symptom**: `/api/users/me` works on Identity Service, but `/api/incidents` returns `401`.
- **Fix**: Ensure `JWT_SECRET` is identical across `identity-service`, `incident-service`, and `notification-service` and is at least 32 UTF-8 characters long.

## 5. Frontend CORS Errors
- **Symptom**: Browser blocks requests from `http://localhost:5173` to `http://localhost:8080`.
- **Fix**: Confirm requests target `http://localhost:8080` (`VITE_API_BASE_URL`), not `8081`/`8082`/`8083` directly, and `FRONTEND_ORIGIN` in `api-gateway` matches `http://localhost:5173`.

## 6. Windows PowerShell `npm.ps1` Execution Policy Error
- **Symptom**: `File npm.ps1 cannot be loaded... not digitally signed`.
- **Fix**: Invoke `npm.cmd install` / `npm.cmd run dev` in PowerShell, or run inside Command Prompt / Git Bash.
