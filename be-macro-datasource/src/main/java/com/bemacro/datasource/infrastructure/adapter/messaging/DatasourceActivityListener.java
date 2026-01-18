package com.bemacro.datasource.infrastructure.adapter.messaging;

import com.bemacro.datasource.application.service.DatasourceHistoryService;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.messaging.enums.ActivityType;
import com.bemacro.messaging.event.activity.DatasourceActivityEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatasourceActivityListener {

    private final DatasourceHistoryService historyService;

    @EventListener
    @Async
    public void onActivity(DatasourceActivityEvent event) {
        log.debug("Received DatasourceActivityEvent: {}", event);

        try {
            HistoryEventType historyType = mapToHistoryType(event.type());
            HistoryStatus historyStatus = mapToHistoryStatus(event.status());

            historyService.recordEvent(
                    event.datasourceId(),
                    historyType,
                    historyStatus,
                    event.message(),
                    event.endpoint(),
                    event.durationMs(),
                    event.actor());
        } catch (Exception e) {
            log.error("Failed to record activity log for event: {}", event, e);
        }
    }

    private HistoryEventType mapToHistoryType(ActivityType type) {
        if (type == null)
            return HistoryEventType.SYNC_STARTED; // Default fallback

        return switch (type) {
            case FETCH_PULL_REQUESTS -> HistoryEventType.FETCH_PULL_REQUESTS;
            case FETCH_COMMITS -> HistoryEventType.FETCH_COMMITS;
            case FETCH_REVIEWS -> HistoryEventType.FETCH_REVIEWS;
            case TEST_CONNECTION -> HistoryEventType.TEST_CONNECTION;
            case WEBHOOK_RECEIVED -> HistoryEventType.WEBHOOK_RECEIVED;
        };
    }

    private HistoryStatus mapToHistoryStatus(String status) {
        if ("SUCCESS".equalsIgnoreCase(status)) {
            return HistoryStatus.SUCCESS;
        } else if ("FAILURE".equalsIgnoreCase(status)) {
            return HistoryStatus.FAILURE;
        }
        return HistoryStatus.IN_PROGRESS;
    }
}
