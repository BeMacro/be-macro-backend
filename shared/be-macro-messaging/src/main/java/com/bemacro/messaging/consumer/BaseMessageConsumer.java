package com.bemacro.messaging.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;

/**
 * Base class for message consumers with common error handling and logging.
 * Extend this class to create typed message consumers.
 *
 * @param <T> the type of message payload
 */
@Slf4j
public abstract class BaseMessageConsumer<T> {

    /**
     * Template method for handling messages with logging and error handling.
     * Call this from your @RabbitListener method.
     *
     * @param payload     the deserialized message payload
     * @param amqpMessage the raw AMQP message (for accessing headers/properties)
     */
    protected void handleMessage(T payload, Message amqpMessage) {
        String messageId = amqpMessage.getMessageProperties().getMessageId();
        String routingKey = amqpMessage.getMessageProperties().getReceivedRoutingKey();
        String queue = amqpMessage.getMessageProperties().getConsumerQueue();

        log.debug("Received message [{}] from queue: {}, routingKey: {}",
                messageId, queue, routingKey);

        try {
            processMessage(payload);
            log.info("Successfully processed message [{}] from queue: {}", messageId, queue);
        } catch (RuntimeException e) {
            log.error("Error processing message [{}] from queue: {}, error: {}",
                    messageId, queue, e.getMessage(), e);
            throw e; // Re-throw to trigger retry/DLQ
        }
    }

    /**
     * Process the message payload. Implement this in your consumer class.
     * Throw an exception if processing fails to trigger retry/DLQ.
     *
     * @param payload the deserialized message payload
     */
    protected abstract void processMessage(T payload);

    /**
     * Get the message type for logging purposes.
     * Override this to provide a custom type name.
     */
    protected String getMessageTypeName() {
        return getClass().getSimpleName();
    }
}
