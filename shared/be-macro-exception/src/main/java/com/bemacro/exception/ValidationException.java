package com.bemacro.exception;

/**
 * Exception thrown when validation fails.
 * Use this for custom validation logic beyond @Valid annotations.
 *
 * <p>Example usage:</p>
 * <pre>
 * throw new ValidationException("email", "Invalid email format");
 * // or
 * throw new ValidationException("Password must be at least 8 characters");
 * </pre>
 */
public class ValidationException extends BeMacroException {

    public ValidationException(String message) {
        super(ErrorCode.VALIDATION_ERROR, message);
    }

    public ValidationException(String field, String message) {
        super(ErrorCode.VALIDATION_ERROR, message, field);
        addMetadata("field", field);
    }

    public ValidationException(String field, String message, Object rejectedValue) {
        super(ErrorCode.VALIDATION_ERROR, message, field, rejectedValue);
        addMetadata("field", field);
        addMetadata("rejectedValue", rejectedValue);
    }

    public ValidationException(String message, Throwable cause) {
        super(ErrorCode.VALIDATION_ERROR, message, cause);
    }
}
