package com.bemacro.integration.core.domain.exception;

import com.bemacro.exception.BeMacroException;
import lombok.Getter;

@Getter
public class IntegrationException extends BeMacroException {

    public IntegrationException(IntegrationErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public IntegrationException(IntegrationErrorCode errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }

    public IntegrationException(IntegrationErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    public IntegrationErrorCode getIntegrationErrorCode() {
        return (IntegrationErrorCode) getErrorCode();
    }
}
