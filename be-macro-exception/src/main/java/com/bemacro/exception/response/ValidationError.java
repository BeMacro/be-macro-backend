package com.bemacro.exception.response;

import lombok.Builder;
import lombok.Value;

/**
 * Represents a single field validation error.
 */
@Value
@Builder
public class ValidationError {
    String field;
    String message;
    String localizedMessage;
    Object rejectedValue;
}
