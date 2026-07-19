package com.bemacro.datasource.infrastructure.adapter.persistence;

import com.bemacro.common.filter.SpecificationBuilder;
import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import com.bemacro.datasource.application.port.output.DatasourceHistoryRepository;
import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceHistoryJpaEntity;
import com.bemacro.datasource.infrastructure.adapter.persistence.mapper.DatasourceHistoryDataAccessMapper;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceHistoryJpaRepository;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.bemacro.datasource.infrastructure.adapter.persistence.DatasourceHistorySpecifications.*;

@Component
@RequiredArgsConstructor
public class DatasourceHistoryPersistenceAdapter implements DatasourceHistoryRepository {

    private final DatasourceHistoryJpaRepository jpaRepository;
    private final DatasourceHistoryDataAccessMapper mapper;

    @Override
    public PortPage<DatasourceHistory> findHistory(UUID datasourceId, HistoryFilterRequest filter, PortPageable portPageable) {
        List<HistoryEventType> eventTypes = getEventTypesByCategory(filter.getCategory());

        // Building specification entirely within infrastructure layer
        Specification<DatasourceHistoryJpaEntity> spec = SpecificationBuilder.<DatasourceHistoryJpaEntity>of()
                .and(hasDatasourceId(datasourceId))
                .and(hasEventTypeIn(eventTypes))
                .and(hasStatus(filter.getStatus()))
                .and(messageContains(filter.getMessage()))
                .and(endpointContains(filter.getEndpoint()))
                .and(occurredBetween(filter.getStartDate(), filter.getEndDate()))
                .and(durationBetween(filter.getMinDuration(), filter.getMaxDuration()))
                .build();

        Pageable springPageable = toSpringPageable(portPageable);
        return PortPage.from(jpaRepository.findAll(spec, springPageable).map(mapper::toDomain));
    }

    private static Pageable toSpringPageable(PortPageable portPageable) {
        if (Objects.isNull(portPageable) || !portPageable.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize());
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(portPageable.getPage(), portPageable.getSize(),
                Sort.by(direction, portPageable.getSortField()));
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
        return jpaRepository.findAllByDatasourceIdForTimeline(datasourceId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<DatasourceHistory> getLastConnectionTests(UUID datasourceId, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return jpaRepository.findLastConnectionTests(datasourceId, pageable).stream().map(mapper::toDomain).toList();
    }

    @Override
    public void deleteByDatasourceId(UUID datasourceId) {
        jpaRepository.deleteByDatasourceId(datasourceId);
    }

    @Override
    public DatasourceHistory save(DatasourceHistory history) {
        DatasourceHistoryJpaEntity jpaEntity = mapper.toJpaEntity(history);
        DatasourceHistoryJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    // Helper logic moved from Service to Adapter (as it relates to query construction)
    private List<HistoryEventType> getEventTypesByCategory(HistoryCategory category) {
        if (Objects.isNull(category) || category == HistoryCategory.ALL) {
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