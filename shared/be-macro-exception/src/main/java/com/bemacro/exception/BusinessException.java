package com.bemacro.exception;

/**
 * General business logic exception.
 * Use this for business rule violations that don't have a more specific exception type.
 */
public class BusinessException extends BeMacroException {

    public BusinessException(ErrorCodeProvider errorCode, String message) {
        super(errorCode, message);
    }

    public BusinessException(ErrorCodeProvider errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }

    public BusinessException(ErrorCodeProvider errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    public BusinessException(ErrorCodeProvider errorCode, String message, Throwable cause, Object... messageParams) {
        super(errorCode, message, cause, messageParams);
    }
}
