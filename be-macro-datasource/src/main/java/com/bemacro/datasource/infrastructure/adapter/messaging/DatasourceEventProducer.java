package com.bemacro.datasource.infrastructure.adapter.messaging;

import com.bemacro.datasource.domain.event.DatasourceHistoryEvent;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.messaging.constant.MessagingConstants;
import com.bemacro.messaging.publisher.MessagePublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatasourceEventProducer {

    private final MessagePublisher messagePublisher;

    public void publishConnectionTestEvent(UUID datasourceId, boolean isConnected, String message, long durationMs,
            String triggerUser) {
        DatasourceHistoryEvent event = DatasourceHistoryEvent.builder()
                .datasourceId(datasourceId)
                .eventType(HistoryEventType.CONNECTION_TESTED)
                .status(isConnected ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE)
                .message(message)
                .durationMs(durationMs)
                .occurredAt(Instant.now())
                .triggerUser(triggerUser)
                .build();

        messagePublisher.publish(MessagingConstants.ROUTING_KEY_DATASOURCE_HISTORY, event);
        log.debug("Published connection test event for datasource: {}", datasourceId);
    }
}
