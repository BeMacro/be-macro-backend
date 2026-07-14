package com.bemacro.messaging.queue;

import com.bemacro.messaging.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime queue registrar for dynamically creating queues with DLQ support
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class QueueRegistrar {

    private final RabbitAdmin rabbitAdmin;
    private final MessagingProperties properties;
    private final TopicExchange mainExchange;
    private final DirectExchange deadLetterExchange;

    private final Map<String, QueueDefinition> registeredQueues = new ConcurrentHashMap<>();

    /**
     * Create a new queue builder
     */
    public QueueBuilder createQueue(String name) {
        return QueueBuilder.queue(name);
    }

    /**
     * Register a queue with its DLQ and bindings
     */
    public void register(QueueDefinition definition) {
        if (registeredQueues.containsKey(definition.getName())) {
            log.warn("Queue {} is already registered, skipping", definition.getName());
            return;
        }

        // Create main queue
        Queue mainQueue = createMainQueue(definition);
        rabbitAdmin.declareQueue(mainQueue);
        log.info("Declared queue: {}", definition.getName());

        // Create binding to main exchange
        Binding mainBinding = BindingBuilder
                .bind(mainQueue)
                .to(mainExchange)
                .with(definition.getRoutingKey());
        rabbitAdmin.declareBinding(mainBinding);
        log.info("Bound queue {} to exchange {} with routing key: {}",
                definition.getName(), mainExchange.getName(), definition.getRoutingKey());

        // Create DLQ if enabled
        if (definition.isDlqEnabled()) {
            Queue dlq = createDlq(definition);
            rabbitAdmin.declareQueue(dlq);
            log.info("Declared DLQ: {}", definition.getDlqName());

            Binding dlqBinding = BindingBuilder
                    .bind(dlq)
                    .to(deadLetterExchange)
                    .with(definition.getDlqName());
            rabbitAdmin.declareBinding(dlqBinding);
            log.info("Bound DLQ {} to DLX {} with routing key: {}",
                    definition.getDlqName(), deadLetterExchange.getName(), definition.getDlqName());
        }

        registeredQueues.put(definition.getName(), definition);
    }

    /**
     * Register a queue using fluent builder and return builder for chaining
     */
    public QueueRegistrar register(QueueBuilder builder) {
        register(builder.build());
        return this;
    }

    private Queue createMainQueue(QueueDefinition definition) {
        org.springframework.amqp.core.QueueBuilder builder = org.springframework.amqp.core.QueueBuilder
                .durable(definition.getName());

        if (definition.isDlqEnabled()) {
            builder.withArgument("x-dead-letter-exchange", properties.getDlq().getExchangeName())
                    .withArgument("x-dead-letter-routing-key", definition.getDlqName());
        }

        return builder.build();
    }

    private Queue createDlq(QueueDefinition definition) {
        return org.springframework.amqp.core.QueueBuilder
                .durable(definition.getDlqName())
                .withArgument("x-message-ttl", definition.getDlqMessageTtl())
                .build();
    }

    /**
     * Get a registered queue definition by name
     */
    public QueueDefinition getQueue(String name) {
        return registeredQueues.get(name);
    }

    /**
     * Check if a queue is registered
     */
    public boolean isRegistered(String name) {
        return registeredQueues.containsKey(name);
    }

    /**
     * Get all registered queue names
     */
    public java.util.Set<String> getRegisteredQueueNames() {
        return registeredQueues.keySet();
    }
}
