package com.bemacro.datasource.service;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.event.DatasourceHistoryEvent;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.repository.DatasourceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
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
    public List<HistoryResponse> getHistory(UUID datasourceId,
            com.bemacro.datasource.model.enums.HistoryCategory category) {
        List<com.bemacro.datasource.model.enums.HistoryEventType> eventTypes = getEventTypesByCategory(category);

        // If category is ALL (or null), return all events
        if (eventTypes == null || eventTypes.isEmpty()) {
            return historyRepository.findByDatasourceIdOrderByOccurredAtDesc(datasourceId).stream()
                    .map(this::toResponse)
                    .collect(Collectors.toList());
        }

        // Otherwise filter by event types
        return historyRepository.findByDatasourceIdAndEventTypeInOrderByOccurredAtDesc(datasourceId, eventTypes)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<com.bemacro.datasource.model.dto.response.TimelineResponse> getTimeline(UUID datasourceId) {
        List<HistoryResponse> allEvents = getHistory(datasourceId,
                com.bemacro.datasource.model.enums.HistoryCategory.ALL);

        // Group by Date (LocalDate)
        java.util.Map<java.time.LocalDate, List<HistoryResponse>> groupedByDate = allEvents.stream()
                .collect(Collectors.groupingBy(
                        event -> java.time.LocalDateTime
                                .ofInstant(event.getOccurredAt(), java.time.ZoneId.systemDefault()).toLocalDate(),
                        java.util.LinkedHashMap::new, // Keep insertion order if stream is ordered? GroupingBy doesn't
                                                      // guarantee order with simple map.
                        // Actually, since input is ordered desc, we should preserve that.
                        // Using LinkedHashMap for the map itself ensures insertion order of keys if we
                        // process sequentially,
                        // but groupingBy doesn't inherently sort keys.
                        // It's better to group then sort the entries.
                        Collectors.toList()));

        // Convert to TimelineResponse list and sort by date descending
        return groupedByDate.entrySet().stream()
                .map(entry -> com.bemacro.datasource.model.dto.response.TimelineResponse.builder()
                        .date(entry.getKey())
                        .events(entry.getValue())
                        .eventCount(entry.getValue().size())
                        .build())
                .sorted((a, b) -> b.getDate().compareTo(a.getDate())) // Newer dates first
                .collect(Collectors.toList());
    }

    private List<com.bemacro.datasource.model.enums.HistoryEventType> getEventTypesByCategory(
            com.bemacro.datasource.model.enums.HistoryCategory category) {
        if (category == null || category == com.bemacro.datasource.model.enums.HistoryCategory.ALL) {
            return null;
        }

        return switch (category) {
            case ACTIVITY -> List.of(
                    com.bemacro.datasource.model.enums.HistoryEventType.DATASOURCE_CREATED,
                    com.bemacro.datasource.model.enums.HistoryEventType.DATASOURCE_UPDATED,
                    com.bemacro.datasource.model.enums.HistoryEventType.DATASOURCE_DELETED,
                    com.bemacro.datasource.model.enums.HistoryEventType.SYNC_STARTED,
                    com.bemacro.datasource.model.enums.HistoryEventType.SYNC_COMPLETED,
                    com.bemacro.datasource.model.enums.HistoryEventType.SYNC_FAILED);
            case CONNECTION -> List.of(
                    com.bemacro.datasource.model.enums.HistoryEventType.CONNECTION_TESTED);
            default -> null;
        };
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
