package com.bemacro.git.domain.constant;

import lombok.Getter;

/**
 * Commit entity / JPA field names.
 * Use {@link #getCode()} as the field name in specifications and criteria.
 */
@Getter
public enum CommitField {

    DEVELOPMENT_ANALYSIS_ID("developmentAnalysisId"),
    REPOSITORY_FULL_NAME("repositoryFullName"),
    AUTHOR_DATE("authorDate"),
    SHA("sha"),
    MESSAGE("message"),
    BRANCH_NAME("branchName"),
    IS_MERGE_COMMIT("isMergeCommit"),
    IS_REVERT_COMMIT("isRevertCommit"),
    IS_REVERTED("isReverted"),
    /** JSONB author object (e.g. author->>'email'). */
    AUTHOR_JSON("author");

    private final String code;

    CommitField(String code) {
        this.code = code;
    }
}
