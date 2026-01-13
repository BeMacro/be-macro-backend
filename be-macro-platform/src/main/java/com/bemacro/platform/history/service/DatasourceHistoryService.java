package com.bemacro.platform.history.service;

import com.bemacro.platform.history.domain.entity.DatasourceHistory;
import com.bemacro.platform.history.dto.HistoryResponse;
import com.bemacro.platform.history.event.DatasourceHistoryEvent;
import com.bemacro.platform.history.repository.DatasourceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryService {

    private final DatasourceHistoryRepository historyRepository;

    @Async
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleHistoryEvent(DatasourceHistoryEvent event) {
        log.info("Processing history event: {} for datasource: {}", event.getEventType(), event.getDatasourceId());

        try {
            DatasourceHistory history = new DatasourceHistory();
            history.setDatasourceId(event.getDatasourceId());
            history.setEventType(event.getEventType());
            history.setStatus(event.getStatus());
            history.setMessage(event.getMessage());
            history.setMetadata(event.getMetadataJson());
            history.setTriggerUser(event.getTriggerUser());
            history.setOccurredAt(event.getOccurredAt());

            historyRepository.save(history);
        } catch (Exception e) {
            log.error("Failed to save history event", e);
        }
    }

    @Transactional(readOnly = true)
    public List<HistoryResponse> getHistory(UUID datasourceId) {
        return historyRepository.findByDatasourceIdOrderByOccurredAtDesc(datasourceId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private HistoryResponse toResponse(DatasourceHistory entity) {
        return HistoryResponse.builder()
                .id(entity.getId())
                .datasourceId(entity.getDatasourceId())
                .eventType(entity.getEventType())
                .status(entity.getStatus())
                .message(entity.getMessage())
                .occurredAt(entity.getOccurredAt())
                .triggerUser(entity.getTriggerUser())
                .build();
    }
}
