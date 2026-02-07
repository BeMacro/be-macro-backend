package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PullRequestReviewJpaRepository extends JpaRepository<PullRequestReviewJpaEntity, UUID> {

    List<PullRequestReviewJpaEntity> findByPullRequestId(UUID pullRequestId);

    void deleteByPullRequestId(UUID pullRequestId);

    @Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM PullRequestReviewJpaEntity r WHERE r.pullRequestId IN (SELECT p.id FROM PullRequestJpaEntity p WHERE p.developmentAnalysisId = :analysisId)")
    void deleteByDevelopmentAnalysisId(@Param("analysisId") UUID analysisId);
}
