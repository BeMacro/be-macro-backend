package com.bemacro.exception;

/**
 * Exception thrown when the user is authenticated but lacks permission to access a resource.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new ForbiddenException("You don't have permission to delete this resource");
 * // or
 * throw new ForbiddenException("Admin role required", "ADMIN");
 * </pre>
 */
public class ForbiddenException extends BeMacroException {

    public ForbiddenException(String message) {
        super(ErrorCode.FORBIDDEN, message);
    }

    public ForbiddenException(String message, String requiredRole) {
        super(ErrorCode.FORBIDDEN, message, requiredRole);
        addMetadata("requiredRole", requiredRole);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(ErrorCode.FORBIDDEN, message, cause);
    }
}
