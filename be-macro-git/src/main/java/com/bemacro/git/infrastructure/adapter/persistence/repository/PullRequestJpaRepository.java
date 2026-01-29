package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA Repository for PullRequestJpaEntity.
 * Query by criteria via {@link com.bemacro.query.specification.JpaSpecification} from {@link com.bemacro.git.infrastructure.adapter.persistence.specification.PullRequestSpecificationFactory} (findAll/count).
 */
@Repository
public interface PullRequestJpaRepository extends JpaRepository<PullRequestJpaEntity, UUID>, JpaSpecificationExecutor<PullRequestJpaEntity> {

        Optional<PullRequestJpaEntity> findByDevelopmentAnalysisIdAndExternalId(UUID developmentAnalysisId, String externalId);

        @Query(value = "SELECT * FROM pull_requests p WHERE :commitSha = ANY(p.commit_shas)", nativeQuery = true)
        List<PullRequestJpaEntity> findByCommitSha(@Param("commitSha") String commitSha);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @Query("DELETE FROM PullRequestJpaEntity p WHERE p.developmentAnalysisId = :developmentAnalysisId AND p.targetRepoFullName = :targetRepoFullName")
        void deleteByDevelopmentAnalysisIdAndTargetRepoFullName(@Param("developmentAnalysisId") UUID developmentAnalysisId,
                        @Param("targetRepoFullName") String targetRepoFullName);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @Query("DELETE FROM PullRequestJpaEntity p WHERE p.developmentAnalysisId = :developmentAnalysisId")
        void deleteByDevelopmentAnalysisId(@Param("developmentAnalysisId") UUID developmentAnalysisId);
}
