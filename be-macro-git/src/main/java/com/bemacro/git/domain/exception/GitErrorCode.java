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
    ANALYSIS_NOT_FOUND("git.error.analysisNotFound", 404),

    // Conflict Errors (409)
    ANALYSIS_ALREADY_EXISTS("git.error.analysisAlreadyExists", 409),

    // Internal Errors (500)
    COMMIT_ANALYSIS_FAILED("git.error.commitAnalysisFailed", 500),
    PR_SYNC_FAILED("git.error.prSyncFailed", 500);

    private final String messageKey;
    private final int httpStatus;
}
