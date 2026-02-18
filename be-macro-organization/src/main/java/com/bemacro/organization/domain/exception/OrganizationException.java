package com.bemacro.organization.domain.exception;

import com.bemacro.exception.BeMacroException;
import lombok.Getter;

@Getter
public class OrganizationException extends BeMacroException {

    public OrganizationException(OrganizationErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public OrganizationException(OrganizationErrorCode errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }

    public OrganizationException(OrganizationErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    public OrganizationErrorCode getOrganizationErrorCode() {
        return (OrganizationErrorCode) getErrorCode();
    }
}
