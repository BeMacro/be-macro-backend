package com.bemacro.messaging.publisher;

/**
 * Interface for publishing messages to RabbitMQ
 */
public interface MessagePublisher {

    /**
     * Publish a message synchronously to the specified routing key
     *
     * @param routingKey the routing key for message routing
     * @param message    the message payload (will be serialized to JSON)
     */
    void publish(String routingKey, Object message);

    /**
     * Publish a message asynchronously to the specified routing key
     *
     * @param routingKey the routing key for message routing
     * @param message    the message payload (will be serialized to JSON)
     */
    void publishAsync(String routingKey, Object message);

    /**
     * Publish a message to a specific exchange with routing key
     *
     * @param exchange   the exchange name
     * @param routingKey the routing key for message routing
     * @param message    the message payload (will be serialized to JSON)
     */
    void publish(String exchange, String routingKey, Object message);
}
