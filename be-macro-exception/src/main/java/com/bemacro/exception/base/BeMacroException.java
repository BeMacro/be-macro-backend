package com.bemacro.exception.base;

import com.bemacro.exception.model.ErrorCode;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public abstract class BeMacroException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> metadata;
    private final Object[] messageParams;

    protected BeMacroException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = null;
    }

    protected BeMacroException(ErrorCode errorCode, String message, Object... messageParams) {
        super(message);
        this.errorCode = errorCode;
        this.metadata = new HashMap<>();
        this.messageParams = messageParams;
    }

    public void addMetadata(String key, Object value) {
        this.metadata.put(key, value);
    }
}
