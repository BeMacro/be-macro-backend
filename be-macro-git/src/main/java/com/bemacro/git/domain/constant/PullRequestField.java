package com.bemacro.git.domain.constant;

import lombok.Getter;

/**
 * PullRequest entity / JPA field names.
 * Use {@link #getCode()} as the field name in specifications and criteria.
 */
@Getter
public enum PullRequestField {

    DEVELOPMENT_ANALYSIS_ID("developmentAnalysisId"),
    TARGET_REPO_FULL_NAME("targetRepoFullName"),
    STATE("state"),
    CREATED_AT("createdAt"),
    UPDATED_AT("updatedAt");

    private final String code;

    PullRequestField(String code) {
        this.code = code;
    }
}
