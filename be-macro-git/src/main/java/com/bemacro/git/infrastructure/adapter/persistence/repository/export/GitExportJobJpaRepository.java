package com.bemacro.git.infrastructure.adapter.persistence.repository.export;

import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportJob;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface GitExportJobJpaRepository extends JpaRepository<GitExportJob, UUID> {

    long countByCreatedByAndPinnedFalse(String createdBy);

    @Query("SELECT j.id FROM GitExportJob j WHERE j.createdBy = :createdBy AND j.pinned = false ORDER BY j.createdAt ASC")
    List<UUID> findOldestUnpinnedByUser(@Param("createdBy") String createdBy, Pageable pageable);

    @Query("SELECT j.id FROM GitExportJob j WHERE j.status = 'FAILED' AND j.createdAt < :threshold AND j.pinned = false")
    List<UUID> findCleanupCandidates(@Param("threshold") Instant threshold);
}
