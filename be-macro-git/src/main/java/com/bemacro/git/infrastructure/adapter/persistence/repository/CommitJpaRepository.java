package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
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
    @Query("DELETE FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId AND c.repositoryFullName = :repositoryFullName")
    void deleteByDevelopmentAnalysisIdAndRepositoryFullName(
            @Param("developmentAnalysisId") UUID developmentAnalysisId,
            @Param("repositoryFullName") String repositoryFullName);

    @Modifying
    @Transactional
    @Query("DELETE FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId")
    void deleteByDevelopmentAnalysisId(@Param("developmentAnalysisId") UUID developmentAnalysisId);

    @Query("SELECT c.sha FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId")
    Set<String> findShasByDevelopmentAnalysisId(@Param("developmentAnalysisId") UUID developmentAnalysisId);

    @Query("SELECT c.sha FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId AND c.repositoryFullName = :repositoryFullName")
    Set<String> findShasByDevelopmentAnalysisIdAndRepositoryFullName(
            @Param("developmentAnalysisId") UUID developmentAnalysisId,
            @Param("repositoryFullName") String repositoryFullName);
}
