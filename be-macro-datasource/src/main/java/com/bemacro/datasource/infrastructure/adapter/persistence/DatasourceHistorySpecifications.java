package com.bemacro.datasource.infrastructure.adapter.persistence;

import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceHistoryJpaEntity;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * JPA Specifications for DatasourceHistory queries.
 * Enables composable, type-safe filtering.
 */
public final class DatasourceHistorySpecifications {

    private DatasourceHistorySpecifications() {
    }

    public static Specification<DatasourceHistoryJpaEntity> hasDatasourceId(UUID datasourceId) {
        if (Objects.isNull(datasourceId))
            return null;
        return (root, query, cb) -> cb.equal(root.get("datasourceId"), datasourceId);
    }

    public static Specification<DatasourceHistoryJpaEntity> hasStatus(HistoryStatus status) {
        if (Objects.isNull(status))
            return null;
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<DatasourceHistoryJpaEntity> hasEventType(HistoryEventType eventType) {
        if (Objects.isNull(eventType))
            return null;
        return (root, query, cb) -> cb.equal(root.get("eventType"), eventType);
    }

    public static Specification<DatasourceHistoryJpaEntity> hasEventTypeIn(List<HistoryEventType> eventTypes) {
        if (CollectionUtils.isEmpty(eventTypes))
            return null;
        return (root, query, cb) -> root.get("eventType").in(eventTypes);
    }

    public static Specification<DatasourceHistoryJpaEntity> messageContains(String message) {
        if (StringUtils.isBlank(message))
            return null;
        return (root, query, cb) -> cb.like(cb.lower(root.get("message")), "%" + message.toLowerCase().trim() + "%");
    }

    public static Specification<DatasourceHistoryJpaEntity> endpointContains(String endpoint) {
        if (StringUtils.isBlank(endpoint))
            return null;
        return (root, query, cb) -> cb.like(cb.lower(root.get("endpoint")), "%" + endpoint.toLowerCase().trim() + "%");
    }

    public static Specification<DatasourceHistoryJpaEntity> occurredAfter(Instant startDate) {
        if (Objects.isNull(startDate))
            return null;
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), startDate);
    }

    public static Specification<DatasourceHistoryJpaEntity> occurredBefore(Instant endDate) {
        if (Objects.isNull(endDate))
            return null;
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("occurredAt"), endDate);
    }

    public static Specification<DatasourceHistoryJpaEntity> occurredBetween(Instant startDate, Instant endDate) {
        if (Objects.isNull(startDate) && Objects.isNull(endDate))
            return null;
        if (Objects.nonNull(startDate) && Objects.nonNull(endDate)) {
            return (root, query, cb) -> cb.between(root.get("occurredAt"), startDate, endDate);
        } else if (Objects.nonNull(startDate)) {
            return occurredAfter(startDate);
        } else {
            return occurredBefore(endDate);
        }
    }

    public static Specification<DatasourceHistoryJpaEntity> durationGreaterThan(Long minDuration) {
        if (Objects.isNull(minDuration))
            return null;
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("durationMs"), minDuration);
    }

    public static Specification<DatasourceHistoryJpaEntity> durationLessThan(Long maxDuration) {
        if (Objects.isNull(maxDuration))
            return null;
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("durationMs"), maxDuration);
    }

    public static Specification<DatasourceHistoryJpaEntity> durationBetween(Long minDuration, Long maxDuration) {
        if (Objects.isNull(minDuration) && Objects.isNull(maxDuration))
            return null;
        if (Objects.nonNull(minDuration) && Objects.nonNull(maxDuration)) {
            return (root, query, cb) -> cb.between(root.get("durationMs"), minDuration, maxDuration);
        } else if (Objects.nonNull(minDuration)) {
            return durationGreaterThan(minDuration);
        } else {
            return durationLessThan(maxDuration);
        }
    }
}