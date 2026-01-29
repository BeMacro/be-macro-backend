package com.bemacro.git.domain.query;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Filter criteria for pull requests.
 * Used for widget data and sync operations; maps to {@link com.bemacro.git.infrastructure.adapter.persistence.specification.PullRequestSpecificationFactory}.
 */
@Getter
@Builder
public class PullRequestFilterCriteria {

    private final UUID developmentAnalysisId;
    private final String targetRepoFullName;
    private final String targetRepoFullNamePrefix;
    private final String state;
    private final Instant createdAtFrom;
    private final Instant createdAtTo;
    private final Instant updatedAtAfter;
}
