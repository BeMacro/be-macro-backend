package com.bemacro.integration.core.presentation.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Response model for pull request data from SCM platforms.
 */
@Builder
public record PullRequestResponse(
        String externalId,
        Integer number,
        String title,
        String description,
        String authorName,
        String authorEmail,
        String authorUsername,
        String sourceBranch,
        String targetBranch,
        PullRequestState state,
        Boolean isDraft,
        Instant createdAt,
        Instant updatedAt,
        Instant mergedAt,
        Instant closedAt,
        String mergedBy,
        String mergeCommitSha,
        String webUrl,
        Integer additions,
        Integer deletions,
        Integer filesChanged,
        Integer commitsCount,
        Integer commentsCount,
        Integer reviewCommentsCount,
        List<String> commitShas,
        List<ReviewResponse> reviews,
        /** Whether the PR had merge conflicts when checked (from provider API). */
        Boolean hasConflicts
) {
    @Builder
    public record ReviewResponse(
            String reviewerName,
            String reviewerEmail,
            String reviewerUsername,
            ReviewState state,
            Instant submittedAt,
            String body
    ) {}
}
