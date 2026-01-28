package com.bemacro.git.domain.valueobject.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Constants for Commit domain field names.
 * Used for searching, sorting, and filtering to avoid hardcoded strings.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommitField {
    public static final String SHA = "id";
    public static final String DATASOURCE_ID = "datasourceId";
    public static final String DEVELOPMENT_ANALYSIS_ID = "developmentAnalysisId";
    public static final String REPOSITORY_FULL_NAME = "repositoryFullName";
    public static final String MESSAGE = "message";
    public static final String AUTHOR_EMAIL = "author.email";
    public static final String AUTHOR_NAME = "author.name";
    public static final String AUTHOR_DATE = "authorDate";
    public static final String COMMITTER_EMAIL = "committer.email";
    public static final String COMMITTER_DATE = "committerDate";
    public static final String BRANCH_NAME = "branchName";

    // Metrics (stored in computedMetrics JSON)
    public static final String METRICS_CONTRIBUTION_SCORE = "computedMetrics.contributionScore";
    public static final String METRICS_TOTAL_ADDITIONS = "computedMetrics.totalAdditions";
    public static final String METRICS_TOTAL_DELETIONS = "computedMetrics.totalDeletions";
}
