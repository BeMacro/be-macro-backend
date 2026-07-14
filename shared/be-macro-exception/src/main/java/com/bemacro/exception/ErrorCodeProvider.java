package com.bemacro.exception;

/**
 * Interface for error codes that can be used across different modules.
 * Each module can create its own ErrorCode enum implementing this interface.
 *
 * <p>Following industry best practices (Google, AWS, Stripe), error codes are
 * string-based using the enum name. HTTP status codes provide numeric context.</p>
 *
 * <p>Example usage in a module:</p>
 * <pre>
 * public enum DatasourceErrorCode implements ErrorCodeProvider {
 *     DATASOURCE_NOT_FOUND("datasource.error.notFound", 404),
 *     DATASOURCE_IN_USE("datasource.error.inUse", 409);
 *
 *     private final String messageKey;
 *     private final int httpStatus;
 *     // constructor, getters...
 * }
 * </pre>
 */
public interface ErrorCodeProvider {

    /**
     * @return Error code identifier (enum name, e.g., "INTERNAL_ERROR", "DATASOURCE_NOT_FOUND")
     */
    default String getCode() {
        return name();
    }

    /**
     * @return Enum constant name (provided by Enum class)
     */
    String name();

    /**
     * @return i18n message key for localization (e.g., "error.notFound")
     */
    String getMessageKey();

    /**
     * @return HTTP status code to return (e.g., 404, 500)
     */
    int getHttpStatus();
}
