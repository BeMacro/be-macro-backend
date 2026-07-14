package com.bemacro.messaging.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "bemacro.messaging", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ExchangeConfig {

    private final MessagingProperties properties;

    /**
     * Main topic exchange for all messages
     */
    @Bean
    public TopicExchange mainExchange() {
        log.info("Creating main exchange: {}", properties.getExchange().getName());
        return ExchangeBuilder
                .topicExchange(properties.getExchange().getName())
                .durable(properties.getExchange().isDurable())
                .build();
    }

    /**
     * Dead Letter Exchange for failed messages
     */
    @Bean
    @ConditionalOnProperty(prefix = "bemacro.messaging.dlq", name = "enabled", havingValue = "true", matchIfMissing = true)
    public DirectExchange deadLetterExchange() {
        log.info("Creating dead letter exchange: {}", properties.getDlq().getExchangeName());
        return ExchangeBuilder
                .directExchange(properties.getDlq().getExchangeName())
                .durable(true)
                .build();
    }
}
