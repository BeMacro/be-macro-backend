package com.bemacro.exception.response;

import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Standard error response structure for API errors.
 *
 * <p>Example response:</p>
 * <pre>
 * {
 *   "code": "DATASOURCE_NOT_FOUND",
 *   "status": 404,
 *   "message": "Datasource not found with id: xxx",
 *   "localizedMessage": "Veri kaynagi bulunamadi",
 *   "timestamp": "2024-01-17T10:30:00Z",
 *   "path": "/api/datasources/xxx"
 * }
 * </pre>
 */
@Value
@Builder
public class ErrorDetails {
    String code;
    int status;
    String message;
    String localizedMessage;
    @Builder.Default
    Instant timestamp = Instant.now();
    String path;
    Map<String, Object> details;
    List<ValidationError> validationErrors;
}
