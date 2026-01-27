package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.integration.core.model.PullRequestState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA Repository for PullRequestJpaEntity.
 */
@Repository
public interface PullRequestJpaRepository extends JpaRepository<PullRequestJpaEntity, UUID> {

        List<PullRequestJpaEntity> findByDatasourceId(UUID datasourceId);

        Page<PullRequestJpaEntity> findByDatasourceId(UUID datasourceId, Pageable pageable);

        Page<PullRequestJpaEntity> findByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName,
                        Pageable pageable);

        Optional<PullRequestJpaEntity> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

        List<PullRequestJpaEntity> findByDatasourceIdAndUpdatedAtAfter(UUID datasourceId, Instant after);

        List<PullRequestJpaEntity> findByDatasourceIdAndState(UUID datasourceId, PullRequestState state);

        List<PullRequestJpaEntity> findByDatasourceIdAndCreatedAtBetween(UUID datasourceId, Instant start, Instant end);

        List<PullRequestJpaEntity> findByDatasourceIdAndTargetRepoFullNameAndCreatedAtBetween(
                        UUID datasourceId, String targetRepoFullName, Instant start, Instant end);

        @Query(value = "SELECT * FROM pull_requests p WHERE :commitSha = ANY(p.commit_shas)", nativeQuery = true)
        List<PullRequestJpaEntity> findByCommitSha(@Param("commitSha") String commitSha);

        long countByDatasourceId(UUID datasourceId);

        long countByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName);

        long countByDatasourceIdAndTargetRepoFullNameStartingWith(UUID datasourceId, String prefix);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @Query("DELETE FROM PullRequestJpaEntity p WHERE p.datasourceId = :datasourceId AND p.targetRepoFullName = :targetRepoFullName")
        void deleteByDatasourceIdAndTargetRepoFullName(@Param("datasourceId") UUID datasourceId,
                        @Param("targetRepoFullName") String targetRepoFullName);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @Query("DELETE FROM PullRequestJpaEntity p WHERE p.datasourceId = :datasourceId")
        void deleteByDatasourceId(@Param("datasourceId") UUID datasourceId);
}
