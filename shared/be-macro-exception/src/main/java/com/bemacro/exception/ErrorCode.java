package com.bemacro.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Generic error codes for common/shared errors across all modules.
 *
 * <p>Error code is derived from enum name (e.g., INTERNAL_ERROR, NOT_FOUND).
 * Module-specific error codes should be defined in their respective modules
 * implementing {@link ErrorCodeProvider} interface.</p>
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode implements ErrorCodeProvider {

    // Server Errors (5xx)
    INTERNAL_ERROR("error.internal", 500),
    NOT_IMPLEMENTED("error.notImplemented", 501),
    SERVICE_UNAVAILABLE("error.serviceUnavailable", 503),

    // Client Errors - Authentication & Authorization (4xx)
    UNAUTHORIZED("error.unauthorized", 401),
    FORBIDDEN("error.forbidden", 403),

    // Client Errors - Request Issues (4xx)
    BAD_REQUEST("error.badRequest", 400),
    VALIDATION_ERROR("error.validation", 400),
    NOT_FOUND("error.notFound", 404),
    METHOD_NOT_ALLOWED("error.methodNotAllowed", 405),
    CONFLICT("error.conflict", 409),
    UNSUPPORTED_MEDIA_TYPE("error.unsupportedMediaType", 415),
    TOO_MANY_REQUESTS("error.tooManyRequests", 429);

    private final String messageKey;
    private final int httpStatus;
}
