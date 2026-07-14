package com.bemacro.messaging.config;

import com.bemacro.messaging.dlq.DeadLetterConfig;
import com.bemacro.messaging.publisher.RabbitMessagePublisher;
import com.bemacro.messaging.queue.QueueRegistrar;
import com.bemacro.messaging.retry.RetryConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ConditionalOnClass(RabbitTemplate.class)
@ConditionalOnProperty(prefix = "bemacro.messaging", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(MessagingProperties.class)
@Import({
        JacksonConfig.class,
        ExchangeConfig.class,
        RabbitMQConfig.class,
        RetryConfig.class,
        DeadLetterConfig.class,
        RabbitMessagePublisher.class,
        QueueRegistrar.class
})
@Slf4j
public class MessagingAutoConfiguration {

    public MessagingAutoConfiguration() {
        log.info("BeMacro Messaging Module initialized");
    }
}
