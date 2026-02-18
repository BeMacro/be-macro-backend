package com.bemacro.integration.core.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum IntegrationErrorCode implements ErrorCodeProvider {

    TOKEN_REQUIRED("integration.error.tokenRequired", 401),
    CONNECTION_FAILED("integration.error.connectionFailed", 400),
    INVALID_CREDENTIALS("integration.error.invalidCredentials", 400),
    API_REQUEST_FAILED("integration.error.apiRequestFailed", 502),
    SYNC_FAILED("integration.error.syncFailed", 502),
    RESOURCE_NOT_FOUND("integration.error.resourceNotFound", 404),
    INTERNAL_INTEGRATION_ERROR("integration.error.internal", 500);

    private final String messageKey;
    private final int httpStatus;
}
