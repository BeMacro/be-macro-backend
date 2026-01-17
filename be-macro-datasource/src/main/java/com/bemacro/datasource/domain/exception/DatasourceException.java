package com.bemacro.datasource.domain.exception;

import com.bemacro.exception.BeMacroException;
import lombok.Getter;

/**
 * Base exception for all datasource-related errors.
 */
@Getter
public abstract class DatasourceException extends BeMacroException {

    protected DatasourceException(DatasourceErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    protected DatasourceException(DatasourceErrorCode errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }

    protected DatasourceException(DatasourceErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    /**
     * Returns the datasource-specific error code.
     * This is a convenience method that casts the generic error code to
     * DatasourceErrorCode.
     */
    public DatasourceErrorCode getDatasourceErrorCode() {
        return (DatasourceErrorCode) getErrorCode();
    }
}
