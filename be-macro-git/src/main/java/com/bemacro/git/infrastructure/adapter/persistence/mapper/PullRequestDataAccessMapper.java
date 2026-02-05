package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.entity.PullRequestSyncState;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class PullRequestDataAccessMapper {

    public PullRequest toDomain(PullRequestJpaEntity entity) {
        if (entity == null)
            return null;

        return PullRequest.builder()
                .id(entity.getId())
                .developmentAnalysisId(entity.getDevelopmentAnalysisId())
                .externalId(entity.getExternalId())
                .number(entity.getNumber())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .author(toContributor(entity.getAuthor()))
                .sourceBranch(entity.getSourceBranch())
                .targetBranch(entity.getTargetBranch())
                .sourceRepoFullName(entity.getSourceRepoFullName())
                .targetRepoFullName(entity.getTargetRepoFullName())
                .state(entity.getState())
                .draft(entity.isDraft())
                .revert(entity.isRevert())
                .revertedRef(entity.getRevertedRef())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .mergedAt(entity.getMergedAt())
                .closedAt(entity.getClosedAt())
                .mergedBy(entity.getMergedBy())
                .mergeCommitSha(entity.getMergeCommitSha())
                .webUrl(entity.getWebUrl())
                .provider(entity.getProvider())
                .commitShas(entity.getCommitShas() != null ? new HashSet<>(entity.getCommitShas()) : new HashSet<>())
                .hasMergeConflicts(entity.getHasMergeConflicts())
                .mergeableState(entity.getMergeableState())
                .conflictsCheckedAt(entity.getConflictsCheckedAt())
                .isQuickFix(entity.getIsQuickFix())
                .quickFixPatternMatched(entity.getQuickFixPatternMatched())
                .hotspotFileCount(entity.getHotspotFileCount())
                .hotspotFiles(entity.getHotspotFiles())
                .bottlenecks(entity.getBottlenecks())
                .build();
    }

    public PullRequestJpaEntity toEntity(PullRequest domain, UUID datasourceId) {
        if (domain == null)
            return null;

        return PullRequestJpaEntity.builder()
                .id(domain.getId())
                .developmentAnalysisId(domain.getDevelopmentAnalysisId())
                .datasourceId(datasourceId)
                .externalId(domain.getExternalId())
                .number(domain.getNumber())
                .title(domain.getTitle())
                .description(domain.getDescription())
                .author(toContributorJson(domain.getAuthor()))
                .sourceBranch(domain.getSourceBranch())
                .targetBranch(domain.getTargetBranch())
                .sourceRepoFullName(domain.getSourceRepoFullName())
                .targetRepoFullName(domain.getTargetRepoFullName())
                .state(domain.getState())
                .draft(domain.isDraft())
                .revert(domain.isRevert())
                .revertedRef(domain.getRevertedRef())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .mergedAt(domain.getMergedAt())
                .closedAt(domain.getClosedAt())
                .mergedBy(domain.getMergedBy())
                .mergeCommitSha(domain.getMergeCommitSha())
                .webUrl(domain.getWebUrl())
                .provider(domain.getProvider())
                .commitShas(domain.getCommitShas() != null ? new HashSet<>(domain.getCommitShas()) : new HashSet<>())
                .hasMergeConflicts(domain.getHasMergeConflicts())
                .mergeableState(domain.getMergeableState())
                .conflictsCheckedAt(domain.getConflictsCheckedAt())
                .isQuickFix(domain.getIsQuickFix())
                .quickFixPatternMatched(domain.getQuickFixPatternMatched())
                .hotspotFileCount(domain.getHotspotFileCount())
                .hotspotFiles(domain.getHotspotFiles())
                .bottlenecks(domain.getBottlenecks())
                .build();
    }

    public PullRequestReview toDomain(PullRequestReviewJpaEntity entity) {
        if (entity == null)
            return null;

        return PullRequestReview.builder()
                .id(entity.getId())
                .pullRequestId(entity.getPullRequestId())
                .externalId(entity.getExternalId())
                .reviewer(toContributor(entity.getReviewer()))
                .state(entity.getState())
                .body(entity.getBody())
                .submittedAt(entity.getSubmittedAt())
                .build();
    }

    public PullRequestReviewJpaEntity toEntity(PullRequestReview domain) {
        if (domain == null)
            return null;

        return PullRequestReviewJpaEntity.builder()
                .id(domain.getId())
                .pullRequestId(domain.getPullRequestId())
                .externalId(domain.getExternalId())
                .reviewer(toContributorJson(domain.getReviewer()))
                .state(domain.getState())
                .body(domain.getBody())
                .submittedAt(domain.getSubmittedAt())
                .build();
    }

    public PullRequestSyncState toDomain(PullRequestSyncStateJpaEntity entity) {
        if (entity == null)
            return null;

        return PullRequestSyncState.builder()
                .id(entity.getId())
                .developmentAnalysisId(entity.getDevelopmentAnalysisId())
                .lastSyncAt(entity.getLastSyncAt())
                .lastPrUpdatedAt(entity.getLastPrUpdatedAt())
                .syncCursor(entity.getSyncCursor())
                .status(entity.getStatus())
                .lastError(entity.getLastError())
                .lastSyncCount(entity.getLastSyncCount())
                .build();
    }

    public PullRequestSyncStateJpaEntity toEntity(PullRequestSyncState domain) {
        if (domain == null)
            return null;

        return PullRequestSyncStateJpaEntity.builder()
                .id(domain.getId())
                .developmentAnalysisId(domain.getDevelopmentAnalysisId())
                .lastSyncAt(domain.getLastSyncAt())
                .lastPrUpdatedAt(domain.getLastPrUpdatedAt())
                .syncCursor(domain.getSyncCursor())
                .status(domain.getStatus())
                .lastError(domain.getLastError())
                .lastSyncCount(domain.getLastSyncCount())
                .build();
    }

    public List<PullRequest> toDomainList(List<PullRequestJpaEntity> entities) {
        if (entities == null)
            return null;
        return entities.stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private Contributor toContributor(ContributorJson json) {
        if (json == null)
            return null;
        return new Contributor(json.getName(), json.getEmail());
    }

    private ContributorJson toContributorJson(Contributor contributor) {
        if (contributor == null)
            return null;
        return new ContributorJson(contributor.name(), contributor.email());
    }
}
