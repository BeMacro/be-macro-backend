package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PullRequestReviewJpaRepository extends JpaRepository<PullRequestReviewJpaEntity, UUID> {

    List<PullRequestReviewJpaEntity> findByPullRequestId(UUID pullRequestId);

    List<PullRequestReviewJpaEntity> findByPullRequestIdIn(Collection<UUID> pullRequestIds);

    void deleteByPullRequestId(UUID pullRequestId);

    @Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM PullRequestReviewJpaEntity r WHERE r.pullRequestId IN (SELECT p.id FROM PullRequestJpaEntity p WHERE p.developmentAnalysisId = :analysisId)")
    void deleteByDevelopmentAnalysisId(@Param("analysisId") UUID analysisId);
}
