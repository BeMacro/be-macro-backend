package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import com.bemacro.git.domain.entity.PullRequestSyncState;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PullRequestDataAccessMapper {

    @Mapping(target = "reviews", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    PullRequest toDomain(PullRequestJpaEntity entity);

    PullRequestJpaEntity toEntity(PullRequest domain);

    PullRequestReview toDomain(PullRequestReviewJpaEntity entity);

    PullRequestReviewJpaEntity toEntity(PullRequestReview domain);

    PullRequestSyncState toDomain(PullRequestSyncStateJpaEntity entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    PullRequestSyncStateJpaEntity toEntity(PullRequestSyncState domain);

    List<PullRequest> toDomainList(List<PullRequestJpaEntity> entities);

    List<PullRequestJpaEntity> toEntityList(List<PullRequest> domains);

    @Named("toContributor")
    default Contributor toContributor(ContributorJson json) {
        if (json == null)
            return null;
        return new Contributor(json.getName(), json.getEmail());
    }

    @Named("toContributorJson")
    default ContributorJson toContributorJson(Contributor contributor) {
        if (contributor == null)
            return null;
        return new ContributorJson(contributor.name(), contributor.email());
    }
}
