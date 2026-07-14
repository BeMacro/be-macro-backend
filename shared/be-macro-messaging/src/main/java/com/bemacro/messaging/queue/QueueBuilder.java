package com.bemacro.messaging.queue;

import lombok.Getter;

/**
 * Fluent builder for creating queue definitions
 */
@Getter
public class QueueBuilder {

    private final String name;
    private String routingKey;
    private boolean durable = true;
    private boolean dlqEnabled = true;
    private String dlqSuffix = ".dlq";
    private long dlqMessageTtl = 604800000L; // 7 days
    private int retryMaxAttempts = 3;
    private long retryInitialInterval = 1000L;
    private double retryMultiplier = 2.0;
    private long retryMaxInterval = 10000L;

    private QueueBuilder(String name) {
        this.name = name;
        this.routingKey = name + ".#";
    }

    /**
     * Create a new queue builder with the given name
     */
    public static QueueBuilder queue(String name) {
        return new QueueBuilder(name);
    }

    /**
     * Set the routing key pattern for this queue
     */
    public QueueBuilder routingKey(String routingKey) {
        this.routingKey = routingKey;
        return this;
    }

    /**
     * Enable or disable durability (default: true)
     */
    public QueueBuilder durable(boolean durable) {
        this.durable = durable;
        return this;
    }

    /**
     * Enable DLQ for this queue (enabled by default)
     */
    public QueueBuilder withDLQ() {
        this.dlqEnabled = true;
        return this;
    }

    /**
     * Disable DLQ for this queue
     */
    public QueueBuilder withoutDLQ() {
        this.dlqEnabled = false;
        return this;
    }

    /**
     * Set custom DLQ suffix
     */
    public QueueBuilder dlqSuffix(String suffix) {
        this.dlqSuffix = suffix;
        return this;
    }

    /**
     * Set DLQ message TTL
     */
    public QueueBuilder dlqMessageTtl(long ttlMs) {
        this.dlqMessageTtl = ttlMs;
        return this;
    }

    /**
     * Configure retry with exponential backoff
     */
    public QueueBuilder withRetry(int maxAttempts, long initialInterval, double multiplier) {
        this.retryMaxAttempts = maxAttempts;
        this.retryInitialInterval = initialInterval;
        this.retryMultiplier = multiplier;
        return this;
    }

    /**
     * Configure retry with exponential backoff including max interval
     */
    public QueueBuilder withRetry(int maxAttempts, long initialInterval, double multiplier, long maxInterval) {
        this.retryMaxAttempts = maxAttempts;
        this.retryInitialInterval = initialInterval;
        this.retryMultiplier = multiplier;
        this.retryMaxInterval = maxInterval;
        return this;
    }

    /**
     * Build the queue definition
     */
    public QueueDefinition build() {
        return new QueueDefinition(
                name,
                routingKey,
                durable,
                dlqEnabled,
                dlqSuffix,
                dlqMessageTtl,
                retryMaxAttempts,
                retryInitialInterval,
                retryMultiplier,
                retryMaxInterval
        );
    }
}
