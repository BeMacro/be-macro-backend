package com.bemacro.exception;

/**
 * Exception thrown when a requested resource is not found.
 * Uses generic NOT_FOUND error code by default.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new ResourceNotFoundException("User", userId);
 * // or
 * throw new ResourceNotFoundException("User not found with id: " + userId);
 * </pre>
 */
public class ResourceNotFoundException extends BeMacroException {

    public ResourceNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(ErrorCode.NOT_FOUND, resourceName + " not found with id: " + identifier, resourceName, identifier);
        addMetadata("resourceName", resourceName);
        addMetadata("identifier", identifier);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(ErrorCode.NOT_FOUND, message, cause);
    }
}
