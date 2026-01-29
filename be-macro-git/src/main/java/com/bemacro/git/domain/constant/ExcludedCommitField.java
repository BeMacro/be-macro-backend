package com.bemacro.git.domain.constant;

import lombok.Getter;

/**
 * ExcludedCommit entity / JPA field names (subquery, correlation).
 * Use {@link #getCode()} as the field name in specifications.
 */
@Getter
public enum ExcludedCommitField {

    ANALYSIS_ID("analysisId"),
    COMMIT_SHA("commitSha");

    private final String code;

    ExcludedCommitField(String code) {
        this.code = code;
    }
}
