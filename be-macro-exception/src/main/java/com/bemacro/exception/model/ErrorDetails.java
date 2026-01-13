package com.bemacro.exception.model;

import lombok.Builder;
import lombok.Value;
import java.util.List;
import java.util.Map;

@Value
@Builder
public class ErrorDetails {
    int code;
    String name;
    String message;
    String localizedMessage;
    Map<String, Object> details;
    List<ValidationError> validationErrors;
}

@Value
@Builder
class ValidationError {
    String field;
    String message;
    String localizedMessage;
    Object rejectedValue;
}
