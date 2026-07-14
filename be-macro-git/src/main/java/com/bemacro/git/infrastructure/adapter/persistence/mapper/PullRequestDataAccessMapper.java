package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.entity.PullRequestSyncState;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PullRequestDataAccessMapper {

    // ==================== PullRequest ====================

    @Mapping(target = "commitShas", expression = "java(entity.getCommitShas() != null ? new java.util.HashSet<>(entity.getCommitShas()) : new java.util.HashSet<>())")
    @Mapping(target = "author", expression = "java(toContributor(entity.getAuthor()))")
    PullRequest toDomain(PullRequestJpaEntity entity);

    @Mapping(target = "commitShas", expression = "java(domain.getCommitShas() != null ? new java.util.HashSet<>(domain.getCommitShas()) : new java.util.HashSet<>())")
    @Mapping(target = "author", expression = "java(toContributorJson(domain.getAuthor()))")
    PullRequestJpaEntity toEntity(PullRequest domain, java.util.UUID datasourceId);

    List<PullRequest> toDomainList(List<PullRequestJpaEntity> entities);

    // ==================== PullRequestReview ====================

    @Mapping(target = "reviewer", expression = "java(toContributor(entity.getReviewer()))")
    PullRequestReview toDomain(PullRequestReviewJpaEntity entity);

    @Mapping(target = "reviewer", expression = "java(toContributorJson(domain.getReviewer()))")
    PullRequestReviewJpaEntity toEntity(PullRequestReview domain);

    // ==================== PullRequestSyncState ====================

    PullRequestSyncState toDomain(PullRequestSyncStateJpaEntity entity);

    PullRequestSyncStateJpaEntity toEntity(PullRequestSyncState domain);

    // ==================== Custom Methods ====================

    default Contributor toContributor(ContributorJson json) {
        if (json == null) {
            return null;
        }
        return new Contributor(json.getName(), json.getEmail());
    }

    default ContributorJson toContributorJson(Contributor contributor) {
        if (contributor == null) {
            return null;
        }
        return new ContributorJson(contributor.name(), contributor.email());
    }
}
