package com.bemacro.exception.base;

import com.bemacro.exception.model.ErrorCode;

public class BusinessException extends BeMacroException {

    public BusinessException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public BusinessException(ErrorCode errorCode, String message, Object... messageParams) {
        super(errorCode, message, messageParams);
    }
}
