package com.bemacro.messaging.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "bemacro.messaging")
public class MessagingProperties {

    /**
     * Enable/disable messaging module
     */
    private boolean enabled = true;

    /**
     * Exchange configuration
     */
    private Exchange exchange = new Exchange();

    /**
     * Dead Letter Queue configuration
     */
    private Dlq dlq = new Dlq();

    /**
     * Retry configuration
     */
    private Retry retry = new Retry();

    @Data
    public static class Exchange {
        /**
         * Main exchange name
         */
        private String name = "bemacro.events";

        /**
         * Exchange type (topic, direct, fanout)
         */
        private String type = "topic";

        /**
         * Whether exchange should survive broker restart
         */
        private boolean durable = true;
    }

    @Data
    public static class Dlq {
        /**
         * Enable/disable DLQ for queues
         */
        private boolean enabled = true;

        /**
         * Suffix for DLQ names
         */
        private String suffix = ".dlq";

        /**
         * Dead Letter Exchange name
         */
        private String exchangeName = "bemacro.events.dlx";

        /**
         * Message TTL in DLQ (milliseconds) - default 7 days
         */
        private long messageTtl = 604800000L;
    }

    @Data
    public static class Retry {
        /**
         * Enable/disable retry mechanism
         */
        private boolean enabled = true;

        /**
         * Maximum number of retry attempts
         */
        private int maxAttempts = 3;

        /**
         * Initial retry interval in milliseconds
         */
        private long initialInterval = 1000L;

        /**
         * Multiplier for exponential backoff
         */
        private double multiplier = 2.0;

        /**
         * Maximum retry interval in milliseconds
         */
        private long maxInterval = 10000L;
    }
}
