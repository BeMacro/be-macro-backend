package com.bemacro.domain.repository;

import com.bemacro.domain.entity.WorkItemSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for accessing WorkItemSource data (The Black Box).
 */
@Repository
public interface WorkItemSourceRepository extends JpaRepository<WorkItemSource, UUID> {

    /**
     * Finds a work item by its immutable external ID within a specific datasource.
     * Use this for UPSERT logic (check existence).
     */
    Optional<WorkItemSource> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    /**
     * Finds all work item sources for a given datasource.
     */
    List<WorkItemSource> findByDatasourceId(UUID datasourceId);

    /**
     * Finds dirty items that need metric re-calculation.
     */
    @Query("SELECT r FROM WorkItemSource r WHERE r.datasourceId = :datasourceId AND r.isDirty = true")
    Iterable<WorkItemSource> findDirtyItemsByDatasource(@Param("datasourceId") UUID datasourceId);

    /**
     * Marks items as clean (processed) after calculation.
     */
    @Modifying
    @Query("UPDATE WorkItemSource r SET r.isDirty = false WHERE r.datasourceId = :datasourceId AND r.isDirty = true")
    void markAllClean(@Param("datasourceId") UUID datasourceId);

    /**
     * Gets the latest sourceUpdatedAt for a datasource.
     * Used to determine the 'since' parameter for incremental sync.
     */
    @Query("SELECT MAX(r.sourceUpdatedAt) FROM WorkItemSource r WHERE r.datasourceId = :datasourceId")
    Optional<Instant> findLatestSourceUpdate(@Param("datasourceId") UUID datasourceId);
}
