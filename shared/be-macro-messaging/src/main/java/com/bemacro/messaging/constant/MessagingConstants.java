package com.bemacro.messaging.constant;

/**
 * Constants for messaging queues, exchanges, and routing keys
 */
public final class MessagingConstants {

    private MessagingConstants() {
        // Private constructor to prevent instantiation
    }

    // Queues
    public static final String QUEUE_DATASOURCE_HISTORY = "datasource.history.queue";

    // Routing Keys
    public static final String ROUTING_KEY_DATASOURCE_HISTORY = "datasource.history.event";
}
