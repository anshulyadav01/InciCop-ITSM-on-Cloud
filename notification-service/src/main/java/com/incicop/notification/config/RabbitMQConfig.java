package com.incicop.notification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange incidentEventsExchange(@Value("${app.rabbitmq.exchange}") String exchangeName) {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange(@Value("${app.rabbitmq.dlx}") String dlxName) {
        return new DirectExchange(dlxName, true, false);
    }

    @Bean
    public Queue deadLetterQueue(@Value("${app.rabbitmq.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with("dead-letter");
    }

    @Bean
    public Queue incidentAssignedQueue(
            @Value("${app.rabbitmq.queues.incident-assigned}") String queueName,
            @Value("${app.rabbitmq.dlx}") String dlxName
    ) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlxName)
                .withArgument("x-dead-letter-routing-key", "dead-letter")
                .build();
    }

    @Bean
    public Queue incidentResolvedQueue(
            @Value("${app.rabbitmq.queues.incident-resolved}") String queueName,
            @Value("${app.rabbitmq.dlx}") String dlxName
    ) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlxName)
                .withArgument("x-dead-letter-routing-key", "dead-letter")
                .build();
    }

    @Bean
    public Binding incidentAssignedBinding(
            Queue incidentAssignedQueue,
            TopicExchange incidentEventsExchange,
            @Value("${app.rabbitmq.routing-keys.incident-assigned}") String routingKey
    ) {
        return BindingBuilder.bind(incidentAssignedQueue).to(incidentEventsExchange).with(routingKey);
    }

    @Bean
    public Binding incidentResolvedBinding(
            Queue incidentResolvedQueue,
            TopicExchange incidentEventsExchange,
            @Value("${app.rabbitmq.routing-keys.incident-resolved}") String routingKey
    ) {
        return BindingBuilder.bind(incidentResolvedQueue).to(incidentEventsExchange).with(routingKey);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
