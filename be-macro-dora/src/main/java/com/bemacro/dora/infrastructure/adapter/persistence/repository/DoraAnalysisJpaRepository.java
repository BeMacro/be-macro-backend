package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisJpaEntity;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface DoraAnalysisJpaRepository extends JpaRepository<DoraAnalysisJpaEntity, UUID> {

    List<DoraAnalysisJpaEntity> findByStatus(DoraAnalysisStatus status);

    @Query("SELECT a FROM DoraAnalysisJpaEntity a WHERE a.schedulerEnabled = true " +
           "AND a.status IN ('IDLE', 'FINISHED') " +
           "AND (a.nextSyncAt IS NULL OR a.nextSyncAt <= :now)")
    List<DoraAnalysisJpaEntity> findReadyForSync(@Param("now") Instant now);

    @Query("SELECT a FROM DoraAnalysisJpaEntity a WHERE a.status = 'RUNNING' " +
           "AND a.updatedAt < :staleThreshold")
    List<DoraAnalysisJpaEntity> findStaleRunning(@Param("staleThreshold") Instant staleThreshold);
}
