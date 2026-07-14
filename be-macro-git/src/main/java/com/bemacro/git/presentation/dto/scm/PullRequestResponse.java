package com.bemacro.git.presentation.dto.scm;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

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
        com.bemacro.git.domain.valueobject.constants.PullRequestState state,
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
        Boolean hasConflicts
) {
    @Builder
    public record ReviewResponse(
            String reviewerName,
            String reviewerEmail,
            String reviewerUsername,
            com.bemacro.git.domain.valueobject.constants.ReviewState state,
            Instant submittedAt,
            String body
    ) {}
}
