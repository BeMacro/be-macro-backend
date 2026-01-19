package com.bemacro.datasource.infrastructure.adapter.persistence.repository;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.messaging.event.HistoryStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface DatasourceHistoryJpaRepository
        extends JpaRepository<DatasourceHistory, UUID>, JpaSpecificationExecutor<DatasourceHistory> {

    @Query("SELECT COUNT(h) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.occurredAt >= :since")
    long countByDatasourceIdAndOccurredAtAfter(@Param("datasourceId") UUID datasourceId,
            @Param("since") Instant since);

    @Query("SELECT AVG(h.durationMs) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.occurredAt >= :since AND h.durationMs IS NOT NULL")
    Double avgDurationByDatasourceIdAndOccurredAtAfter(@Param("datasourceId") UUID datasourceId,
            @Param("since") Instant since);

    @Query("SELECT COUNT(h) FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.status = :status AND h.occurredAt >= :since")
    long countByDatasourceIdAndStatusAndOccurredAtAfter(
            @Param("datasourceId") UUID datasourceId,
            @Param("status") HistoryStatus status,
            @Param("since") Instant since);

    @Query("SELECT h FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId ORDER BY h.occurredAt DESC")
    List<DatasourceHistory> findAllByDatasourceIdForTimeline(@Param("datasourceId") UUID datasourceId);

    @Query("SELECT h FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId AND h.eventType = 'CONNECTION_TEST' ORDER BY h.occurredAt DESC")
    List<DatasourceHistory> findLastConnectionTests(@Param("datasourceId") UUID datasourceId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM DatasourceHistory h WHERE h.datasourceId = :datasourceId")
    void deleteByDatasourceId(@Param("datasourceId") UUID datasourceId);
}
