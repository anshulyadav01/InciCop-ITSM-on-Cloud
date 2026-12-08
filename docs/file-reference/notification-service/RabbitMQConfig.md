# `RabbitMQConfig.java` (`notification-service`)

- **Source Path**: [RabbitMQConfig.java](file:///e:/InciCop/notification-service/src/main/java/com/incicop/notification/config/RabbitMQConfig.java)
- **Purpose**: Declares durable RabbitMQ exchange, queues, dead-letter exchange/queue, bindings, and JSON message converter.

## Topology Declared
- `incicop.events.exchange` (`TopicExchange`)
- `incicop.notifications.incident-assigned.queue` (bound to `incident.assigned`, DLX `incicop.events.dlx`)
- `incicop.notifications.incident-resolved.queue` (bound to `incident.resolved`, DLX `incicop.events.dlx`)
- `incicop.notifications.dlq` (bound to `incicop.events.dlx` with `dead-letter`)

## Cross-Service Deserialization
Uses `Jackson2JavaTypeMapper.TypePrecedence.INFERRED` so JSON payloads published from `com.incicop.incident.event.*` deserialize cleanly into `com.incicop.notification.event.*`.
