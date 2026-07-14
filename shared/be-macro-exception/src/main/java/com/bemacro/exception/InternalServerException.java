package com.bemacro.exception;

/**
 * Exception thrown for unexpected internal server errors.
 * Use this when an unexpected condition occurs that prevents normal operation.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new InternalServerException("Failed to process request", cause);
 * </pre>
 */
public class InternalServerException extends BeMacroException {

    public InternalServerException(String message) {
        super(ErrorCode.INTERNAL_ERROR, message);
    }

    public InternalServerException(String message, Throwable cause) {
        super(ErrorCode.INTERNAL_ERROR, message, cause);
    }
}
