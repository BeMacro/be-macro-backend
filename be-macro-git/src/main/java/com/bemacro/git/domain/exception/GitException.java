package com.bemacro.git.domain.exception;

import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ErrorCodeProvider;

/**
 * Base exception for Git module operations.
 * Supports both generic ErrorCode and module-specific GitErrorCode.
 *
 * @author Ömer Karabaş
 */
public class GitException extends BeMacroException {

    public GitException(String message) {
        super(ErrorCode.INTERNAL_ERROR, message);
    }

    public GitException(String message, Throwable cause) {
        super(ErrorCode.INTERNAL_ERROR, message, cause);
    }

    public GitException(ErrorCodeProvider errorCode, String message) {
        super(errorCode, message);
    }

    public GitException(ErrorCodeProvider errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }

    public GitException(ErrorCodeProvider errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    public GitException(ErrorCodeProvider errorCode, String message, Throwable cause, Object... messageParams) {
        super(errorCode, message, cause, messageParams);
    }

    /**
     * Returns the git-specific error code if available.
     * This is a convenience method that casts the generic error code to GitErrorCode.
     */
    public GitErrorCode getGitErrorCode() {
        if (getErrorCode() instanceof GitErrorCode) {
            return (GitErrorCode) getErrorCode();
        }
        return null;
    }
}
