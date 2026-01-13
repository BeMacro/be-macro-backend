package com.bemacro.datasource.service;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.event.DatasourceHistoryEvent;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryPageResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.datasource.repository.DatasourceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing datasource history/activity logs
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryService {

    private final DatasourceHistoryRepository historyRepository;

    // ========================
    // Event Listener
    // ========================

    @EventListener
    @Transactional
    public void handleHistoryEvent(DatasourceHistoryEvent event) {
        log.debug("Handling history event: {} for datasource: {}", event.getEventType(), event.getDatasourceId());

        DatasourceHistory history = DatasourceHistory.builder()
                .datasourceId(event.getDatasourceId())
                .eventType(event.getEventType())
                .status(event.getStatus())
                .message(event.getMessage())
                .endpoint(event.getEndpoint())
                .durationMs(event.getDurationMs())
                .occurredAt(Instant.now())
                .triggerUser(event.getTriggerUser())
                .errorDetails(event.getErrorDetails())
                .build();

        historyRepository.save(history);
        log.info("Saved history event: {} for datasource: {}", event.getEventType(), event.getDatasourceId());
    }

    // ========================
    // Query Methods
    // ========================

    /**
     * Get paginated and filtered history
     */
    @Transactional(readOnly = true)
    public HistoryPageResponse getHistory(UUID datasourceId, HistoryFilterRequest filter) {
        Sort sort = Sort.by(
                "DESC".equalsIgnoreCase(filter.getSortDirection()) ? Sort.Direction.DESC : Sort.Direction.ASC,
                filter.getSortBy());
        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        Page<DatasourceHistory> page;

        List<HistoryEventType> eventTypes = getEventTypesByCategory(filter.getCategory());

        if (eventTypes != null && filter.getStatus() != null) {
            page = historyRepository.findByDatasourceIdAndEventTypeInAndStatus(
                    datasourceId, eventTypes, filter.getStatus(), pageable);
        } else if (eventTypes != null) {
            page = historyRepository.findByDatasourceIdAndEventTypeIn(datasourceId, eventTypes, pageable);
        } else if (filter.getStatus() != null) {
            page = historyRepository.findByDatasourceIdAndStatus(datasourceId, filter.getStatus(), pageable);
        } else {
            page = historyRepository.findByDatasourceId(datasourceId, pageable);
        }

        List<HistoryResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return HistoryPageResponse.builder()
                .content(content)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .hasNext(page.hasNext())
                .hasPrevious(page.hasPrevious())
                .build();
    }

    /**
     * Get stats for dashboard cards (Total Runs 24h, Avg Duration, Success Rate)
     */
    @Transactional(readOnly = true)
    public DatasourceStatsResponse getStats(UUID datasourceId) {
        Instant since24h = Instant.now().minus(24, ChronoUnit.HOURS);

        long totalRuns = historyRepository.countByDatasourceIdAndOccurredAtAfter(datasourceId, since24h);
        Double avgDuration = historyRepository.avgDurationByDatasourceIdAndOccurredAtAfter(datasourceId, since24h);
        long successCount = historyRepository.countByDatasourceIdAndStatusAndOccurredAtAfter(
                datasourceId, HistoryStatus.SUCCESS, since24h);
        long failureCount = historyRepository.countByDatasourceIdAndStatusAndOccurredAtAfter(
                datasourceId, HistoryStatus.FAILURE, since24h);

        double successRate = totalRuns > 0 ? (double) successCount / totalRuns * 100 : 0.0;

        return DatasourceStatsResponse.builder()
                .totalRuns24h(totalRuns)
                .avgDurationMs(avgDuration != null ? avgDuration : 0.0)
                .successRate(successRate)
                .successCount(successCount)
                .failureCount(failureCount)
                .build();
    }

    /**
     * Get timeline view (grouped by date)
     */
    @Transactional(readOnly = true)
    public List<TimelineResponse> getTimeline(UUID datasourceId) {
        List<DatasourceHistory> allEvents = historyRepository.findAllByDatasourceIdForTimeline(datasourceId);

        Map<LocalDate, List<HistoryResponse>> groupedByDate = allEvents.stream()
                .map(this::toResponse)
                .collect(Collectors.groupingBy(
                        event -> LocalDate.ofInstant(event.getOccurredAt(), ZoneId.systemDefault()),
                        LinkedHashMap::new,
                        Collectors.toList()));

        return groupedByDate.entrySet().stream()
                .map(entry -> TimelineResponse.builder()
                        .date(entry.getKey())
                        .events(entry.getValue())
                        .eventCount(entry.getValue().size())
                        .build())
                .sorted((a, b) -> b.getDate().compareTo(a.getDate()))
                .collect(Collectors.toList());
    }

    // ========================
    // Helper Methods
    // ========================

    private List<HistoryEventType> getEventTypesByCategory(HistoryCategory category) {
        if (category == null || category == HistoryCategory.ALL) {
            return null;
        }

        return switch (category) {
            case ACTIVITY -> List.of(
                    HistoryEventType.DATASOURCE_CREATED,
                    HistoryEventType.DATASOURCE_UPDATED,
                    HistoryEventType.DATASOURCE_DELETED,
                    HistoryEventType.SYNC_STARTED,
                    HistoryEventType.SYNC_COMPLETED,
                    HistoryEventType.SYNC_FAILED);
            case CONNECTION -> List.of(HistoryEventType.CONNECTION_TESTED);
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
                .endpoint(entity.getEndpoint())
                .durationMs(entity.getDurationMs())
                .occurredAt(entity.getOccurredAt())
                .triggerUser(entity.getTriggerUser())
                .build();
    }
}
