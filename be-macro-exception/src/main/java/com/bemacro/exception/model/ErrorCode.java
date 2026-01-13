package com.bemacro.exception.model;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // Generic Errors (1000-1999)
    INTERNAL_ERROR(1000, "error.internal", 500),
    VALIDATION_ERROR(1001, "error.validation", 400),
    NOT_FOUND(1002, "error.notFound", 404),
    CONFLICT(1003, "error.conflict", 409),
    UNAUTHORIZED(1004, "error.unauthorized", 401),
    FORBIDDEN(1005, "error.forbidden", 403),

    // Datasource Errors (2000-2999)
    DATASOURCE_NOT_FOUND(2001, "datasource.error.notFound", 404),
    DATASOURCE_NAME_CONFLICT(2002, "datasource.error.nameConflict", 409),
    DATASOURCE_ALREADY_EXISTS(2003, "datasource.error.alreadyExists", 409),

    // Connection Errors (3000-3999)
    CONNECTION_TEST_FAILED(3001, "connection.error.testFailed", 502),

    // GitHub Errors (4000-4099)
    GITHUB_AUTHENTICATION_FAILED(4001, "github.error.authFailed", 401),
    GITHUB_RATE_LIMIT_EXCEEDED(4002, "github.error.rateLimitExceeded", 429),
    GITHUB_API_ERROR(4005, "github.error.apiError", 502);

    private final int code;
    private final String messageKey;
    private final int httpStatus;

    ErrorCode(int code, String messageKey, int httpStatus) {
        this.code = code;
        this.messageKey = messageKey;
        this.httpStatus = httpStatus;
    }
}
