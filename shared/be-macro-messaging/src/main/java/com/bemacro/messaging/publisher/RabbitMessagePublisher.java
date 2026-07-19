package com.bemacro.messaging.publisher;

import com.bemacro.messaging.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitMessagePublisher implements MessagePublisher {

    private final RabbitTemplate rabbitTemplate;
    private final MessagingProperties properties;

    @Override
    public void publish(String routingKey, Object message) {
        publish(properties.getExchange().getName(), routingKey, message);
    }

    @Override
    @Async
    public void publishAsync(String routingKey, Object message) {
        publish(routingKey, message);
    }

    @Override
    public void publish(String exchange, String routingKey, Object message) {
        String messageId = UUID.randomUUID().toString();

        log.debug("Publishing message [{}] to exchange: {}, routingKey: {}",
                messageId, exchange, routingKey);

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, message, msg -> {
                msg.getMessageProperties().setMessageId(messageId);
                return msg;
            });

            log.info("Published message [{}] to exchange: {}, routingKey: {}",
                    messageId, exchange, routingKey);
        } catch (AmqpException e) {
            log.error("Failed to publish message [{}] to exchange: {}, routingKey: {}, error: {}",
                    messageId, exchange, routingKey, e.getMessage(), e);
            throw e;
        }
    }
}
