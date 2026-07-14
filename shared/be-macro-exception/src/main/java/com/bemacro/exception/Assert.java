package com.bemacro.exception;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * Utility class for assertion checks with ErrorCodeProvider and message key support.
 *
 * <p>Context-aware helpers: {@code validate*} methods use {@link ValidationException},
 * {@code require*} methods use {@link BusinessException}.
 */
public final class Assert {

    private Assert() {
    }

    // ==================== Default Exception Factory ====================

    private static final ExceptionFactory DEFAULT_FACTORY = BusinessException::new;

    private static final ExceptionFactory VALIDATION_FACTORY = (code, msg, params) -> {
        if (params != null && params.length > 0 && params[0] instanceof String) {
            String field = (String) params[0];
            Object rejectedValue = params.length > 1 ? params[1] : null;
            return new ValidationException(field, msg, rejectedValue);
        }
        return new ValidationException(msg);
    };

    // ==================== Null Assertions ====================

    public static void notNull(Object value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (value == null) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    // ==================== Empty/Blank Assertions ====================

    public static void notBlank(String value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (StringUtils.isBlank(value)) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    public static void notEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (CollectionUtils.isEmpty(value)) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    public static void notEmpty(Map<?, ?> value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (MapUtils.isEmpty(value)) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    // ==================== Boolean Assertions ====================

    public static void isTrue(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (!condition) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    public static void isFalse(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (condition) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    public static void requireState(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (!condition) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    // ==================== Optional Assertions ====================

    public static <T> T requirePresent(Optional<T> optional, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (optional == null || optional.isEmpty()) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
        return optional.get();
    }

    // ==================== Context-Aware Helper Methods ====================

    public static void validateNotNull(Object value, String messageKey, Object... params) {
        if (value == null) {
            throw VALIDATION_FACTORY.create(ErrorCode.VALIDATION_ERROR, messageKey, params);
        }
    }

    public static void requireNotNull(Object value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        if (value == null) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey, params);
        }
    }

    public static void requireNotEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey) {
        if (CollectionUtils.isEmpty(value)) {
            throw DEFAULT_FACTORY.create(errorCode, messageKey);
        }
    }
}
