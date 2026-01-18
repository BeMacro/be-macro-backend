package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PullRequestReviewJpaRepository extends JpaRepository<PullRequestReviewJpaEntity, UUID> {

    List<PullRequestReviewJpaEntity> findByPullRequestId(UUID pullRequestId);

    void deleteByPullRequestId(UUID pullRequestId);
}
