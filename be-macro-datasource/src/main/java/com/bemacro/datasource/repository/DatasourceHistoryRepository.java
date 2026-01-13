package com.bemacro.datasource.repository;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for DatasourceHistory - handles all activity log queries
 */
@Repository
public interface DatasourceHistoryRepository
        extends JpaRepository<DatasourceHistory, UUID>, JpaSpecificationExecutor<DatasourceHistory> {

    // Basic queries
    List<DatasourceHistory> findByDatasourceIdOrderByOccurredAtDesc(UUID datasourceId);

    Page<DatasourceHistory> findByDatasourceId(UUID datasourceId, Pageable pageable);

    // Filter by event types (for category filtering)
    Page<DatasourceHistory> findByDatasourceIdAndEventTypeIn(
            UUID datasourceId,
            List<HistoryEventType> eventTypes,
            Pageable pageable);

    // Filter by status
    Page<DatasourceHistory> findByDatasourceIdAndStatus(
            UUID datasourceId,
            HistoryStatus status,
            Pageable pageable);

    // Combined filters
    Page<DatasourceHistory> findByDatasourceIdAndEventTypeInAndStatus(
            UUID datasourceId,
            List<HistoryEventType> eventTypes,
            HistoryStatus status,
            Pageable pageable);

    // Stats queries
    @Query("SELECT COUNT(h) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.occurredAt >= :since")
    long countByDatasourceIdAndOccurredAtAfter(@Param("datasourceId") UUID datasourceId, @Param("since") Instant since);

    @Query("SELECT AVG(h.durationMs) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.occurredAt >= :since AND h.durationMs IS NOT NULL")
    Double avgDurationByDatasourceIdAndOccurredAtAfter(@Param("datasourceId") UUID datasourceId,
            @Param("since") Instant since);

    @Query("SELECT COUNT(h) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.status = :status AND h.occurredAt >= :since")
    long countByDatasourceIdAndStatusAndOccurredAtAfter(
            @Param("datasourceId") UUID datasourceId,
            @Param("status") HistoryStatus status,
            @Param("since") Instant since);

    // Timeline query (grouped by date)
    @Query("SELECT h FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId ORDER BY h.occurredAt DESC")
    List<DatasourceHistory> findAllByDatasourceIdForTimeline(@Param("datasourceId") UUID datasourceId);

    // Search by message or endpoint
    @Query("SELECT h FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND (LOWER(h.message) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(h.endpoint) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DatasourceHistory> searchByMessageOrEndpoint(
            @Param("datasourceId") UUID datasourceId,
            @Param("search") String search,
            Pageable pageable);
}
