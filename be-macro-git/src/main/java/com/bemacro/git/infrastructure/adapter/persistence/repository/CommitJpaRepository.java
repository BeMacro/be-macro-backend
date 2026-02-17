package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * JPA Repository for CommitJpaEntity.
 * All query logic via {@link org.springframework.data.jpa.domain.Specification} (see {@link com.bemacro.git.infrastructure.adapter.persistence.specification.CommitSpecifications}
 * and {@link com.bemacro.git.infrastructure.adapter.persistence.specification.CommitSpecificationFactory}).
 * Only bulk delete and SHA projection kept as JPQL for efficiency.
 */
@Repository
public interface CommitJpaRepository extends JpaRepository<CommitJpaEntity, String>, JpaSpecificationExecutor<CommitJpaEntity>, CommitJpaRepositoryCustom {

    @Modifying
    @Transactional
    @Query("DELETE FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId")
    void deleteByDevelopmentAnalysisId(@Param("developmentAnalysisId") UUID developmentAnalysisId);

    /**
     * Finds commits needing metrics calculation.
     * Returns commits where metricsCalculatedAt is null OR configHash doesn't match.
     */
    @Query("""
        SELECT c FROM CommitJpaEntity c
        WHERE c.developmentAnalysisId = :analysisId
          AND (c.metricsCalculatedAt IS NULL OR c.configHash IS NULL OR c.configHash <> :configHash)
        ORDER BY c.authorDate DESC
        """)
    List<CommitJpaEntity> findCommitsNeedingMetricsCalculation(
            @Param("analysisId") UUID analysisId,
            @Param("configHash") String configHash,
            org.springframework.data.domain.Pageable pageable);
}
