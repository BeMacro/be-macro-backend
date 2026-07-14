package com.bemacro.exception;

/**
 * Exception thrown when there's a conflict with the current state of a resource.
 * Typically used for duplicate entries, concurrent modifications, etc.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new ConflictException("User", "email", "user@example.com");
 * // or
 * throw new ConflictException("A user with this email already exists");
 * </pre>
 */
public class ConflictException extends BeMacroException {

    public ConflictException(String message) {
        super(ErrorCode.CONFLICT, message);
    }

    public ConflictException(String resourceName, String field, Object value) {
        super(ErrorCode.CONFLICT, resourceName + " with " + field + " '" + value + "' already exists",
                resourceName, field, value);
        addMetadata("resourceName", resourceName);
        addMetadata("field", field);
        addMetadata("value", value);
    }

    public ConflictException(String message, Throwable cause) {
        super(ErrorCode.CONFLICT, message, cause);
    }
}
