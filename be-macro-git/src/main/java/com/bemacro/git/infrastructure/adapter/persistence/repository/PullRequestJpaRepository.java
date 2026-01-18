package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.integration.core.model.PullRequestState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PullRequestJpaRepository extends JpaRepository<PullRequestJpaEntity, UUID> {

    Optional<PullRequestJpaEntity> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    List<PullRequestJpaEntity> findByDatasourceId(UUID datasourceId);

    List<PullRequestJpaEntity> findByDatasourceIdAndUpdatedAtAfter(UUID datasourceId, Instant updatedAt);

    List<PullRequestJpaEntity> findByDatasourceIdAndState(UUID datasourceId, PullRequestState state);

    @Query(value = "SELECT * FROM pull_requests WHERE :commitSha = ANY(commitShas)", nativeQuery = true)
    List<PullRequestJpaEntity> findByCommitSha(@Param("commitSha") String commitSha);

    long countByDatasourceId(UUID datasourceId);

    void deleteByDatasourceId(UUID datasourceId);
}
