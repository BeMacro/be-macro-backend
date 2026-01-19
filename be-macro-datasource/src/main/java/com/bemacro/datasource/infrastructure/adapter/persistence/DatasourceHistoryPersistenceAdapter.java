package com.bemacro.datasource.infrastructure.adapter.persistence;

import com.bemacro.common.filter.SpecificationBuilder;
import com.bemacro.datasource.application.port.output.DatasourceHistoryRepository;
import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceHistoryJpaRepository;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.bemacro.datasource.infrastructure.adapter.persistence.DatasourceHistorySpecifications.*;

/**
 * Adapter implementation for DatasourceHistoryRepository port.
 * Handles mapping between Domain/Application requests and JPA specifications.
 */
@Component
@RequiredArgsConstructor
public class DatasourceHistoryPersistenceAdapter implements DatasourceHistoryRepository {

    private final DatasourceHistoryJpaRepository jpaRepository;

    @Override
    public Page<DatasourceHistory> findHistory(UUID datasourceId, HistoryFilterRequest filter, Pageable pageable) {
        List<HistoryEventType> eventTypes = getEventTypesByCategory(filter.getCategory());

        // Building specification entirely within infrastructure layer
        Specification<DatasourceHistory> spec = SpecificationBuilder.<DatasourceHistory>of()
                .and(hasDatasourceId(datasourceId))
                .and(hasEventTypeIn(eventTypes))
                .and(hasStatus(filter.getStatus()))
                .and(messageContains(filter.getMessage()))
                .and(endpointContains(filter.getEndpoint()))
                .and(occurredBetween(filter.getStartDate(), filter.getEndDate()))
                .and(durationBetween(filter.getMinDuration(), filter.getMaxDuration()))
                .build();

        return jpaRepository.findAll(spec, pageable);
    }

    @Override
    public long countRunsSince(UUID datasourceId, Instant since) {
        return jpaRepository.countByDatasourceIdAndOccurredAtAfter(datasourceId, since);
    }

    @Override
    public Double getAvgDurationSince(UUID datasourceId, Instant since) {
        return jpaRepository.avgDurationByDatasourceIdAndOccurredAtAfter(datasourceId, since);
    }

    @Override
    public long countByStatusSince(UUID datasourceId, HistoryStatus status, Instant since) {
        return jpaRepository.countByDatasourceIdAndStatusAndOccurredAtAfter(datasourceId, status, since);
    }

    @Override
    public List<DatasourceHistory> getTimelineEvents(UUID datasourceId) {
        return jpaRepository.findAllByDatasourceIdForTimeline(datasourceId);
    }

    @Override
    public List<DatasourceHistory> getLastConnectionTests(UUID datasourceId, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return jpaRepository.findLastConnectionTests(datasourceId, pageable);
    }

    @Override
    public void deleteByDatasourceId(UUID datasourceId) {
        jpaRepository.deleteByDatasourceId(datasourceId);
    }

    @Override
    public DatasourceHistory save(DatasourceHistory history) {
        return jpaRepository.save(history);
    }

    // Helper logic moved from Service to Adapter (as it relates to query
    // construction)
    private List<HistoryEventType> getEventTypesByCategory(HistoryCategory category) {
        if (category == null || category == HistoryCategory.ALL) {
            return null;
        }

        return switch (category) {
            case ACTIVITY -> List.of(
                    HistoryEventType.COMMIT_SYNC,
                    HistoryEventType.PULL_REQUEST_SYNC);
            case CONNECTION -> List.of(HistoryEventType.CONNECTION_TEST);
            default -> null; // Should not happen with current enum
        };
    }
}
