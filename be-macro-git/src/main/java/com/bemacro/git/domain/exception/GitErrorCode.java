package com.bemacro.git.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Git module-specific error codes.
 *
 * <p>Error code is derived from enum name (e.g., COMMIT_NOT_FOUND).
 * Implements {@link ErrorCodeProvider} for integration with the
 * centralized exception handling framework.</p>
 */
@Getter
@RequiredArgsConstructor
public enum GitErrorCode implements ErrorCodeProvider {

    // Not Found Errors (404)
    COMMIT_NOT_FOUND("git.error.commitNotFound", 404),
    PULL_REQUEST_NOT_FOUND("git.error.pullRequestNotFound", 404),
    ANALYSIS_NOT_FOUND("git.error.analysisNotFound", 404),
    REPOSITORY_NOT_FOUND("git.error.repositoryNotFound", 404),

    // Validation Errors (400)
    INVALID_COMMIT_SHA("git.error.invalidCommitSha", 400),
    INVALID_REPOSITORY_NAME("git.error.invalidRepositoryName", 400),
    INVALID_DATE_RANGE("git.error.invalidDateRange", 400),
    INVALID_ANALYSIS_ID("git.error.invalidAnalysisId", 400),

    // Conflict Errors (409)
    ANALYSIS_ALREADY_EXISTS("git.error.analysisAlreadyExists", 409),
    COMMIT_ALREADY_EXISTS("git.error.commitAlreadyExists", 409),

    // Internal Errors (500)
    REPOSITORY_CLONE_FAILED("git.error.repositoryCloneFailed", 500),
    COMMIT_ANALYSIS_FAILED("git.error.commitAnalysisFailed", 500),
    BLAME_EXTRACTION_FAILED("git.error.blameExtractionFailed", 500),
    METRIC_CALCULATION_FAILED("git.error.metricCalculationFailed", 500);

    private final String messageKey;
    private final int httpStatus;
}
