package com.incicop.incident.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class IncidentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(IncidentEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String incidentAssignedRoutingKey;
    private final String incidentResolvedRoutingKey;

    public IncidentEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.exchange}") String exchange,
            @Value("${app.rabbitmq.routing-keys.incident-assigned}") String incidentAssignedRoutingKey,
            @Value("${app.rabbitmq.routing-keys.incident-resolved}") String incidentResolvedRoutingKey
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.incidentAssignedRoutingKey = incidentAssignedRoutingKey;
        this.incidentResolvedRoutingKey = incidentResolvedRoutingKey;
    }

    public void publishIncidentAssigned(IncidentAssignedEvent event) {
        publishAfterCommit(incidentAssignedRoutingKey, event);
    }

    public void publishIncidentResolved(IncidentResolvedEvent event) {
        publishAfterCommit(incidentResolvedRoutingKey, event);
    }

    private void publishAfterCommit(String routingKey, Object payload) {
        Runnable sendTask = () -> {
            try {
                rabbitTemplate.convertAndSend(exchange, routingKey, payload);
                log.info("Published event to exchange={} routingKey={}", exchange, routingKey);
            } catch (Exception ex) {
                log.error("Failed to publish event to exchange={} routingKey={}: {}", exchange, routingKey, ex.getMessage());
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendTask.run();
                }
            });
        } else {
            sendTask.run();
        }
    }
}
