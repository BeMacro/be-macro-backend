package com.bemacro.messaging.dlq;

import com.bemacro.messaging.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.listener.api.RabbitListenerErrorHandler;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "bemacro.messaging.dlq", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeadLetterConfig {

    private final MessagingProperties properties;

    /**
     * Error handler that logs failed messages and sends them to DLQ
     */
    @Bean("dlqErrorHandler")
    public RabbitListenerErrorHandler dlqErrorHandler() {
        return (amqpMessage, message, exception) -> {
            logDeadLetterMessage(amqpMessage, exception);
            throw exception; // Re-throw to trigger DLQ routing
        };
    }

    private void logDeadLetterMessage(Message amqpMessage, ListenerExecutionFailedException exception) {
        String messageId = amqpMessage.getMessageProperties().getMessageId();
        String routingKey = amqpMessage.getMessageProperties().getReceivedRoutingKey();
        String queue = amqpMessage.getMessageProperties().getConsumerQueue();

        Throwable cause = exception.getCause() != null ? exception.getCause() : exception;

        log.error("Message failed processing and will be sent to DLQ - messageId: {}, queue: {}, routingKey: {}, error: {}",
                messageId,
                queue,
                routingKey,
                cause.getMessage());

        // Log message headers for debugging
        Map<String, Object> headers = amqpMessage.getMessageProperties().getHeaders();
        if (MapUtils.isNotEmpty(headers)) {
            log.debug("Failed message headers: {}", headers);
        }
    }

    /**
     * Returns the DLQ name for a given queue
     */
    public String getDlqName(String queueName) {
        return queueName + properties.getDlq().getSuffix();
    }
}
