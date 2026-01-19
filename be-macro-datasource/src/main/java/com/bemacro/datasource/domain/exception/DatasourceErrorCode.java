package com.bemacro.datasource.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Datasource module-specific error codes.
 *
 * <p>Error code is derived from enum name (e.g., DATASOURCE_NOT_FOUND).
 * Implements {@link ErrorCodeProvider} for integration with the
 * centralized exception handling framework.</p>
 */
@Getter
@RequiredArgsConstructor
public enum DatasourceErrorCode implements ErrorCodeProvider {

    DATASOURCE_NOT_FOUND("datasource.error.notFound", 404),
    DATASOURCE_NAME_CONFLICT("datasource.error.nameConflict", 409),
    DATASOURCE_ALREADY_EXISTS("datasource.error.alreadyExists", 409),
    DATASOURCE_IN_USE("datasource.error.inUse", 409),
    DATASOURCE_CONNECTION_FAILED("datasource.error.connectionFailed", 500),
    DATASOURCE_INVALID_CREDENTIALS("datasource.error.invalidCredentials", 400),
    DATASOURCE_TOKEN_NOT_CHANGED("datasource.error.tokenNotChanged", 400),
    DATASOURCE_VALIDATION_ERROR("datasource.error.validationError", 400);

    private final String messageKey;
    private final int httpStatus;
}
