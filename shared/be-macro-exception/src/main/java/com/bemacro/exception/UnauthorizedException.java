package com.bemacro.exception;

/**
 * Exception thrown when authentication is required but not provided or invalid.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new UnauthorizedException("Invalid credentials");
 * // or
 * throw new UnauthorizedException("Token has expired");
 * </pre>
 */
public class UnauthorizedException extends BeMacroException {

    public UnauthorizedException(String message) {
        super(ErrorCode.UNAUTHORIZED, message);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(ErrorCode.UNAUTHORIZED, message, cause);
    }
}
