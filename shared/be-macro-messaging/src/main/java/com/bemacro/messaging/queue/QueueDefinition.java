package com.bemacro.messaging.queue;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Represents a queue definition with all its configuration
 */
@Data
@AllArgsConstructor
public class QueueDefinition {

    private String name;
    private String routingKey;
    private boolean durable;
    private boolean dlqEnabled;
    private String dlqSuffix;
    private long dlqMessageTtl;
    private int retryMaxAttempts;
    private long retryInitialInterval;
    private double retryMultiplier;
    private long retryMaxInterval;

    /**
     * Get the DLQ name for this queue
     */
    public String getDlqName() {
        return name + dlqSuffix;
    }
}
