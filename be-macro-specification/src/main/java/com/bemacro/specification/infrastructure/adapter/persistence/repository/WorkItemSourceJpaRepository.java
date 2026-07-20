package com.bemacro.specification.infrastructure.adapter.persistence.repository;

import com.bemacro.specification.infrastructure.adapter.persistence.entity.WorkItemSourceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkItemSourceJpaRepository extends JpaRepository<WorkItemSourceJpaEntity, UUID> {

    Optional<WorkItemSourceJpaEntity> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    List<WorkItemSourceJpaEntity> findByDatasourceIdAndExternalIdIn(UUID datasourceId, Collection<String> externalIds);

    List<WorkItemSourceJpaEntity> findByDatasourceId(UUID datasourceId);

    @Query("SELECT r FROM WorkItemSourceJpaEntity r WHERE r.datasourceId = :datasourceId AND r.isDirty = true")
    Iterable<WorkItemSourceJpaEntity> findDirtyItemsByDatasource(@Param("datasourceId") UUID datasourceId);

    @Modifying
    @Query("UPDATE WorkItemSourceJpaEntity r SET r.isDirty = false WHERE r.id IN (:ids) AND r.isDirty = true")
    void markAllClean(@Param("ids") List<UUID> ids);

    @Query("SELECT MAX(r.sourceUpdatedAt) FROM WorkItemSourceJpaEntity r WHERE r.datasourceId = :datasourceId")
    Optional<Instant> findLatestSourceUpdate(@Param("datasourceId") UUID datasourceId);
}
