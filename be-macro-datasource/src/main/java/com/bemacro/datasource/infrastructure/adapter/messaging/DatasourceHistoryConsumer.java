package com.bemacro.datasource.infrastructure.adapter.messaging;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.application.port.output.DatasourceHistoryRepository;
import com.bemacro.messaging.event.DatasourceHistoryEvent;
import com.bemacro.messaging.constant.MessagingConstants;
import com.bemacro.messaging.consumer.BaseMessageConsumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Consumer for datasource history events using SDK BaseMessageConsumer pattern.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryConsumer extends BaseMessageConsumer<DatasourceHistoryEvent> {

    private final DatasourceHistoryRepository historyRepository;

    @RabbitListener(queues = MessagingConstants.QUEUE_DATASOURCE_HISTORY)
    @Transactional
    public void listen(DatasourceHistoryEvent event, Message message) {
        handleMessage(event, message);
    }

    @Override
    protected void processMessage(DatasourceHistoryEvent event) {
        log.debug("Processing history event: {} for datasource: {}",
                event.getEventType(), event.getDatasourceId());

        Instant occurredAt = event.getOccurredAt() != null ? event.getOccurredAt() : Instant.now();

        DatasourceHistory history = DatasourceHistory.builder()
                .datasourceId(event.getDatasourceId())
                .eventType(event.getEventType())
                .status(event.getStatus())
                .message(event.getMessage())
                .endpoint(event.getEndpoint())
                .durationMs(event.getDurationMs())
                .occurredAt(occurredAt)
                .triggerUser(event.getTriggerUser())
                .errorDetails(event.getErrorDetails())
                .build();

        try {
            DatasourceHistory saved = historyRepository.save(history);
            log.info("Saved history event: {} for datasource: {}, id: {}, eventType: {}, status: {}",
                    event.getEventType(), event.getDatasourceId(), saved.getId(), 
                    saved.getEventType(), saved.getStatus());
        } catch (Exception e) {
            log.error("Failed to save history event: {} for datasource: {}, error: {}",
                    event.getEventType(), event.getDatasourceId(), e.getMessage(), e);
            throw e; // Re-throw to trigger transaction rollback
        }
    }
}
