package com.bemacro.datasource.application.service;

import com.bemacro.common.model.PageResponse;
import com.bemacro.datasource.application.port.output.DatasourceHistoryRepository;
import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.messaging.event.HistoryStatus;
import com.bemacro.messaging.event.HistoryEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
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
        // Query Methods
        // ========================

        @Transactional(readOnly = true)
        public PageResponse<HistoryResponse> getHistory(UUID datasourceId, HistoryFilterRequest filter) {
                // Delegate query construction to the Port Adapter
                Page<DatasourceHistory> page = historyRepository.findHistory(datasourceId, filter,
                                filter.toPageable("occurredAt"));

                return PageResponse.from(page, this::toResponse);
        }

        @Transactional(readOnly = true)
        public DatasourceStatsResponse getStats(UUID datasourceId) {
                Instant since24h = Instant.now().minus(24, ChronoUnit.HOURS);

                long totalRuns = historyRepository.countRunsSince(datasourceId, since24h);
                Double avgDuration = historyRepository.getAvgDurationSince(datasourceId, since24h);
                long successCount = historyRepository.countByStatusSince(datasourceId, HistoryStatus.SUCCESS, since24h);
                long failureCount = historyRepository.countByStatusSince(datasourceId, HistoryStatus.FAILURE, since24h);

                double successRate = totalRuns > 0 ? (double) successCount / totalRuns * 100 : 0.0;

                return DatasourceStatsResponse.builder()
                                .totalRuns24h(totalRuns)
                                .avgDurationMs(avgDuration != null ? avgDuration : 0.0)
                                .successRate(successRate)
                                .successCount(successCount)
                                .failureCount(failureCount)
                                .build();
        }

        @Transactional(readOnly = true)
        public List<TimelineResponse> getTimeline(UUID datasourceId) {
                List<DatasourceHistory> allEvents = historyRepository.getTimelineEvents(datasourceId);

                return allEvents.stream()
                                .map(this::toResponse)
                                .collect(Collectors.groupingBy(
                                                event -> LocalDate.ofInstant(event.getOccurredAt(),
                                                                ZoneId.systemDefault()),
                                                LinkedHashMap::new,
                                                Collectors.toList()))
                                .entrySet().stream()
                                .map(entry -> TimelineResponse.builder()
                                                .date(entry.getKey())
                                                .events(entry.getValue())
                                                .eventCount(entry.getValue().size())
                                                .build())
                                .sorted((a, b) -> b.getDate().compareTo(a.getDate()))
                                .collect(Collectors.toList());
        }

        @Transactional(readOnly = true)
        public List<DatasourceHistory> getLastConnectionTests(UUID datasourceId, int limit) {
                return historyRepository.getLastConnectionTests(datasourceId, limit);
        }

        // ========================
        // Command Methods
        // ========================

        @Transactional
        public void recordEvent(UUID datasourceId, HistoryEventType eventType, HistoryStatus status, String message,
                        String endpoint, Long durationMs, String user) {
                DatasourceHistory history = DatasourceHistory.builder()
                                .datasourceId(datasourceId)
                                .eventType(eventType)
                                .status(status)
                                .message(message)
                                .endpoint(endpoint)
                                .durationMs(durationMs)
                                .occurredAt(Instant.now())
                                .triggerUser(user)
                                .build();

                historyRepository.save(history);
                log.debug("Recorded history event: type={}, status={}, datasource={}", eventType, status, datasourceId);
        }

        @Transactional
        public void deleteByDatasourceId(UUID datasourceId) {
                historyRepository.deleteByDatasourceId(datasourceId);
                log.debug("Deleted all history for datasource: {}", datasourceId);
        }

        // ========================
        // Helper Methods
        // ========================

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
