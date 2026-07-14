package com.bemacro.widgetexport.domain.exception;

import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCodeProvider;

public class ExportException extends BeMacroException {

    public ExportException(ErrorCodeProvider errorCode) {
        super(errorCode, errorCode.getMessageKey());
    }

    public ExportException(ErrorCodeProvider errorCode, String message) {
        super(errorCode, message);
    }

    public ExportException(ErrorCodeProvider errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
