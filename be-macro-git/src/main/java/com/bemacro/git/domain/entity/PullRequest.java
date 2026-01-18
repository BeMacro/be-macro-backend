package com.bemacro.git.domain.entity;

import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.core.model.ReviewState;
import com.bemacro.git.domain.valueobject.Contributor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Pull Request domain entity.
 * Stats (additions, deletions) are calculated from linked commits at runtime.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequest {

    private UUID id;
    private UUID datasourceId;
    private String externalId;
    private Integer number;
    private String title;
    private String description;
    private Contributor author;
    private String sourceBranch;
    private String targetBranch;
    private String sourceRepoFullName;
    private String targetRepoFullName;
    private PullRequestState state;
    private boolean draft;
    private boolean revert;
    private String revertedRef;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant mergedAt;
    private Instant closedAt;
    private String mergedBy;
    private String mergeCommitSha;
    private String webUrl;
    private String provider;

    @Builder.Default
    private List<PullRequestReview> reviews = new ArrayList<>();

    @Builder.Default
    private Set<String> commitShas = new HashSet<>();

    public Long timeToMergeHours() {
        if (mergedAt == null || createdAt == null)
            return null;
        return java.time.Duration.between(createdAt, mergedAt).toHours();
    }

    public Long timeToFirstReviewHours() {
        if (reviews.isEmpty() || createdAt == null)
            return null;

        Instant firstReview = reviews.stream()
                .map(PullRequestReview::getSubmittedAt)
                .filter(java.util.Objects::nonNull)
                .min(Instant::compareTo)
                .orElse(null);

        if (firstReview == null)
            return null;
        return java.time.Duration.between(createdAt, firstReview).toHours();
    }

    public int approvalCount() {
        return (int) reviews.stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .count();
    }

    public int reviewerCount() {
        return (int) reviews.stream()
                .map(r -> r.getReviewer().email())
                .distinct()
                .count();
    }
}
