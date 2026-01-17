package com.bemacro.exception;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Abstract base exception for all BeMacro application exceptions.
 * This class uses {@link ErrorCodeProvider} interface, allowing both generic
 * error codes and module-specific error codes to be used.
 *
 * <p>Subclasses can use any enum that implements {@link ErrorCodeProvider}:</p>
 * <ul>
 *   <li>Generic: {@link ErrorCode}</li>
 *   <li>Module-specific: Custom enums implementing ErrorCodeProvider</li>
 * </ul>
 *
 * <p>Example usage:</p>
 * <pre>
 * // Using generic ErrorCode
 * throw new BusinessException(ErrorCode.NOT_FOUND, "Resource not found");
 *
 * // Using module-specific error code
 * throw new DatasourceException(DatasourceErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found");
 * </pre>
 */
@Getter
public abstract class BeMacroException extends RuntimeException {

    private final ErrorCodeProvider errorCode;
    private final Map<String, Object> metadata;
    private final Object[] messageParams;

    protected BeMacroException(ErrorCodeProvider errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = null;
    }

    protected BeMacroException(ErrorCodeProvider errorCode, String message, Object... messageParams) {
        super(message);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = messageParams;
    }

    protected BeMacroException(ErrorCodeProvider errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = null;
    }

    protected BeMacroException(ErrorCodeProvider errorCode, String message, Throwable cause, Object... messageParams) {
        super(message, cause);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = messageParams;
    }

    /**
     * Add contextual metadata to the exception.
     * This metadata will be included in the error response.
     *
     * @param key   metadata key
     * @param value metadata value
     * @return this exception for method chaining
     */
    public BeMacroException addMetadata(String key, Object value) {
        this.metadata.put(key, value);
        return this;
    }

    /**
     * Add multiple metadata entries at once.
     *
     * @param metadata map of metadata entries
     * @return this exception for method chaining
     */
    public BeMacroException addMetadata(Map<String, Object> metadata) {
        this.metadata.putAll(metadata);
        return this;
    }
}
