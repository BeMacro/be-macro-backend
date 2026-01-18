package com.bemacro.git.domain.exception;

import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCode;

/**
 * Base exception for Git module operations.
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
}
