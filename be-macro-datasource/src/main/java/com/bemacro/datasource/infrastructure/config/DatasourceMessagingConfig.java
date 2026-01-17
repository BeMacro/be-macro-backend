package com.bemacro.datasource.infrastructure.config;

import com.bemacro.messaging.constant.MessagingConstants;
import com.bemacro.messaging.queue.QueueDefinition;
import com.bemacro.messaging.queue.QueueRegistrar;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DatasourceMessagingConfig {

    private final QueueRegistrar queueRegistrar;

    @PostConstruct
    public void registerQueues() {
        queueRegistrar.register(new QueueDefinition(
                MessagingConstants.QUEUE_DATASOURCE_HISTORY,
                MessagingConstants.ROUTING_KEY_DATASOURCE_HISTORY,
                true,
                true,
                ".dlq",
                604800000L,
                3,
                1000L,
                2.0,
                10000L));
    }
}
