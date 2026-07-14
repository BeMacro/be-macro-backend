package com.bemacro.exception;

/**
 * Functional interface for creating custom exceptions in Assert utility.
 * Allows flexible exception type selection based on context.
 *
 * <p>Example usage:</p>
 * <pre>
 * Assert.notNull(value, ErrorCode.NOT_FOUND, "error.notFound",
 *     (code, msg, params) -> new ResourceNotFoundException(msg));
 * </pre>
 */
@FunctionalInterface
public interface ExceptionFactory {

    /**
     * Creates a BeMacroException instance.
     *
     * @param errorCode     the error code provider
     * @param message       the exception message
     * @param messageParams optional message parameters for localization
     * @return a BeMacroException instance
     */
    BeMacroException create(ErrorCodeProvider errorCode, String message, Object... messageParams);
}
