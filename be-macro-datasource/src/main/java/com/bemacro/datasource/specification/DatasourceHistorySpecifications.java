package com.bemacro.datasource.specification;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA Specifications for DatasourceHistory queries.
 * Enables composable, type-safe filtering.
 */
public final class DatasourceHistorySpecifications {

    private DatasourceHistorySpecifications() {
        // Utility class
    }

    public static Specification<DatasourceHistory> hasDatasourceId(UUID datasourceId) {
        if (datasourceId == null)
            return null;
        return (root, query, cb) -> cb.equal(root.get("datasourceId"), datasourceId);
    }

    public static Specification<DatasourceHistory> hasStatus(HistoryStatus status) {
        if (status == null)
            return null;
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<DatasourceHistory> hasEventType(HistoryEventType eventType) {
        if (eventType == null)
            return null;
        return (root, query, cb) -> cb.equal(root.get("eventType"), eventType);
    }

    public static Specification<DatasourceHistory> hasEventTypeIn(List<HistoryEventType> eventTypes) {
        if (eventTypes == null || eventTypes.isEmpty())
            return null;
        return (root, query, cb) -> root.get("eventType").in(eventTypes);
    }

    public static Specification<DatasourceHistory> messageContains(String message) {
        if (message == null || message.isBlank())
            return null;
        return (root, query, cb) -> cb.like(cb.lower(root.get("message")), "%" + message.toLowerCase().trim() + "%");
    }

    public static Specification<DatasourceHistory> endpointContains(String endpoint) {
        if (endpoint == null || endpoint.isBlank())
            return null;
        return (root, query, cb) -> cb.like(cb.lower(root.get("endpoint")), "%" + endpoint.toLowerCase().trim() + "%");
    }

    public static Specification<DatasourceHistory> occurredAfter(Instant startDate) {
        if (startDate == null)
            return null;
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), startDate);
    }

    public static Specification<DatasourceHistory> occurredBefore(Instant endDate) {
        if (endDate == null)
            return null;
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("occurredAt"), endDate);
    }

    public static Specification<DatasourceHistory> occurredBetween(Instant startDate, Instant endDate) {
        if (startDate == null && endDate == null)
            return null;
        if (startDate != null && endDate != null) {
            return (root, query, cb) -> cb.between(root.get("occurredAt"), startDate, endDate);
        } else if (startDate != null) {
            return occurredAfter(startDate);
        } else {
            return occurredBefore(endDate);
        }
    }

    public static Specification<DatasourceHistory> durationGreaterThan(Long minDuration) {
        if (minDuration == null)
            return null;
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("durationMs"), minDuration);
    }

    public static Specification<DatasourceHistory> durationLessThan(Long maxDuration) {
        if (maxDuration == null)
            return null;
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("durationMs"), maxDuration);
    }

    public static Specification<DatasourceHistory> durationBetween(Long minDuration, Long maxDuration) {
        if (minDuration == null && maxDuration == null)
            return null;
        if (minDuration != null && maxDuration != null) {
            return (root, query, cb) -> cb.between(root.get("durationMs"), minDuration, maxDuration);
        } else if (minDuration != null) {
            return durationGreaterThan(minDuration);
        } else {
            return durationLessThan(maxDuration);
        }
    }
}
