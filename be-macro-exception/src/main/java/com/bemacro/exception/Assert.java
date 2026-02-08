package com.bemacro.exception;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * Utility class for assertion checks with ErrorCodeProvider and message key support.
 * Provides comprehensive assertion methods to avoid repetitive if-throw blocks.
 *
 * <p>Default exception strategy: {@link BusinessException}</p>
 * <p>Context-aware helpers: validate*() methods use {@link ValidationException}, require*() methods use {@link BusinessException}</p>
 *
 * <p>Example usage:</p>
 * <pre>
 * // General usage (BusinessException)
 * Assert.notNull(value, ErrorCode.BAD_REQUEST, "error.valueRequired");
 *
 * // Input validation (ValidationException)
 * Assert.validateNotNull(email, "error.emailRequired");
 *
 * // Business logic (BusinessException)
 * Assert.requireNotNull(datasource, ErrorCode.NOT_FOUND, "error.datasourceNotFound");
 * Assert.requireState(!analysis.isRunning(), ErrorCode.CONFLICT, "error.analysisAlreadyRunning");
 *
 * // Custom exception
 * Assert.notNull(value, ErrorCode.NOT_FOUND, "error.notFound",
 *     (code, msg, params) -> new ResourceNotFoundException(msg));
 * </pre>
 */
public final class Assert {

    private Assert() {
        // Utility class - prevent instantiation
    }

    // ==================== Default Exception Factory ====================

    /**
     * Default exception factory that creates BusinessException instances.
     */
    private static final ExceptionFactory DEFAULT_FACTORY = BusinessException::new;

    /**
     * Validation exception factory that creates ValidationException instances.
     */
    private static final ExceptionFactory VALIDATION_FACTORY = (code, msg, params) -> {
        if (params != null && params.length > 0 && params[0] instanceof String) {
            String field = (String) params[0];
            Object rejectedValue = params.length > 1 ? params[1] : null;
            return new ValidationException(field, msg, rejectedValue);
        }
        return new ValidationException(msg);
    };

    // ==================== Null Assertions ====================

    /**
     * Asserts that an object is not null.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null
     */
    public static void notNull(Object value, ErrorCodeProvider errorCode, String messageKey) {
        notNull(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that an object is not null.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null
     */
    public static void notNull(Object value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notNull(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that an object is not null with custom exception factory.
     *
     * @param value            the object to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null
     */
    public static void notNull(Object value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notNull(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that an object is not null with custom exception factory.
     *
     * @param value            the object to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null
     */
    public static void notNull(Object value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (value == null) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that an object is null.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is not null
     */
    public static void isNull(Object value, ErrorCodeProvider errorCode, String messageKey) {
        isNull(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that an object is null.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is not null
     */
    public static void isNull(Object value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        isNull(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that an object is null with custom exception factory.
     *
     * @param value            the object to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is not null
     */
    public static void isNull(Object value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        isNull(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that an object is null with custom exception factory.
     *
     * @param value            the object to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is not null
     */
    public static void isNull(Object value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (value != null) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    // ==================== Context-Aware Helper Methods ====================

    /**
     * Validates that an object is not null (throws ValidationException).
     * Use this for input validation.
     *
     * @param value      the object to check
     * @param messageKey the message key for localization
     * @throws ValidationException if value is null
     */
    public static void validateNotNull(Object value, String messageKey) {
        notNull(value, ErrorCode.VALIDATION_ERROR, messageKey, VALIDATION_FACTORY);
    }

    /**
     * Validates that an object is not null (throws ValidationException).
     * Use this for input validation.
     *
     * @param value      the object to check
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws ValidationException if value is null
     */
    public static void validateNotNull(Object value, String messageKey, Object... params) {
        notNull(value, ErrorCode.VALIDATION_ERROR, messageKey, VALIDATION_FACTORY, params);
    }

    /**
     * Requires that an object is not null (throws BusinessException).
     * Use this for business logic checks.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BusinessException if value is null
     */
    public static void requireNotNull(Object value, ErrorCodeProvider errorCode, String messageKey) {
        notNull(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Requires that an object is not null (throws BusinessException).
     * Use this for business logic checks.
     *
     * @param value      the object to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BusinessException if value is null
     */
    public static void requireNotNull(Object value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notNull(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    // ==================== Empty/Blank Assertions ====================

    /**
     * Asserts that a string is not empty (not null and not empty).
     *
     * @param value      the string to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(String value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a string is not empty (not null and not empty).
     *
     * @param value      the string to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(String value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a string is not empty with custom exception factory.
     *
     * @param value            the string to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(String value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notEmpty(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a string is not empty with custom exception factory.
     *
     * @param value            the string to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(String value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (StringUtils.isEmpty(value)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that a collection is not empty (not null and not empty).
     *
     * @param value      the collection to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a collection is not empty (not null and not empty).
     *
     * @param value      the collection to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a collection is not empty with custom exception factory.
     *
     * @param value            the collection to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notEmpty(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a collection is not empty with custom exception factory.
     *
     * @param value            the collection to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (CollectionUtils.isEmpty(value)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that a map is not empty (not null and not empty).
     *
     * @param value      the map to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Map<?, ?> value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a map is not empty (not null and not empty).
     *
     * @param value      the map to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Map<?, ?> value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a map is not empty with custom exception factory.
     *
     * @param value            the map to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Map<?, ?> value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notEmpty(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a map is not empty with custom exception factory.
     *
     * @param value            the map to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Map<?, ?> value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (MapUtils.isEmpty(value)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that an array is not empty (not null and length > 0).
     *
     * @param value      the array to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Object[] value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that an array is not empty (not null and length > 0).
     *
     * @param value      the array to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Object[] value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that an array is not empty with custom exception factory.
     *
     * @param value            the array to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Object[] value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notEmpty(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that an array is not empty with custom exception factory.
     *
     * @param value            the array to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null or empty
     */
    public static void notEmpty(Object[] value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (ArrayUtils.isEmpty(value)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that a string is not blank (not null, not empty, and not only whitespace).
     *
     * @param value      the string to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if value is null, empty, or blank
     */
    public static void notBlank(String value, ErrorCodeProvider errorCode, String messageKey) {
        notBlank(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a string is not blank (not null, not empty, and not only whitespace).
     *
     * @param value      the string to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if value is null, empty, or blank
     */
    public static void notBlank(String value, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notBlank(value, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a string is not blank with custom exception factory.
     *
     * @param value            the string to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if value is null, empty, or blank
     */
    public static void notBlank(String value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notBlank(value, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a string is not blank with custom exception factory.
     *
     * @param value            the string to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if value is null, empty, or blank
     */
    public static void notBlank(String value, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (StringUtils.isBlank(value)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Validates that a string is not empty (throws ValidationException).
     * Use this for input validation.
     *
     * @param value      the string to check
     * @param messageKey the message key for localization
     * @throws ValidationException if value is null or empty
     */
    public static void validateNotEmpty(String value, String messageKey) {
        notEmpty(value, ErrorCode.VALIDATION_ERROR, messageKey, VALIDATION_FACTORY);
    }

    /**
     * Validates that a collection is not empty (throws ValidationException).
     * Use this for input validation.
     *
     * @param value      the collection to check
     * @param messageKey the message key for localization
     * @throws ValidationException if value is null or empty
     */
    public static void validateNotEmpty(Collection<?> value, String messageKey) {
        notEmpty(value, ErrorCode.VALIDATION_ERROR, messageKey, VALIDATION_FACTORY);
    }

    /**
     * Requires that a string is not empty (throws BusinessException).
     * Use this for business logic checks.
     *
     * @param value      the string to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BusinessException if value is null or empty
     */
    public static void requireNotEmpty(String value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Requires that a collection is not empty (throws BusinessException).
     * Use this for business logic checks.
     *
     * @param value      the collection to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BusinessException if value is null or empty
     */
    public static void requireNotEmpty(Collection<?> value, ErrorCodeProvider errorCode, String messageKey) {
        notEmpty(value, errorCode, messageKey, DEFAULT_FACTORY);
    }

    // ==================== Boolean Assertions ====================

    /**
     * Asserts that a condition is true.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if condition is false
     */
    public static void isTrue(boolean condition, ErrorCodeProvider errorCode, String messageKey) {
        isTrue(condition, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a condition is true.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if condition is false
     */
    public static void isTrue(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        isTrue(condition, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a condition is true with custom exception factory.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if condition is false
     */
    public static void isTrue(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        isTrue(condition, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a condition is true with custom exception factory.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if condition is false
     */
    public static void isTrue(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (!condition) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that a condition is false.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if condition is true
     */
    public static void isFalse(boolean condition, ErrorCodeProvider errorCode, String messageKey) {
        isFalse(condition, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a condition is false.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if condition is true
     */
    public static void isFalse(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        isFalse(condition, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a condition is false with custom exception factory.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if condition is true
     */
    public static void isFalse(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        isFalse(condition, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a condition is false with custom exception factory.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if condition is true
     */
    public static void isFalse(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (condition) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Requires that a state condition is true (throws BusinessException).
     * Use this for business logic state checks.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BusinessException if condition is false
     */
    public static void requireState(boolean condition, ErrorCodeProvider errorCode, String messageKey) {
        isTrue(condition, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Requires that a state condition is true (throws BusinessException).
     * Use this for business logic state checks.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BusinessException if condition is false
     */
    public static void requireState(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        isTrue(condition, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    // ==================== Equality Assertions ====================

    /**
     * Asserts that two objects are equal.
     *
     * @param actual     the actual value
     * @param expected   the expected value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if values are not equal
     */
    public static void equals(Object actual, Object expected, ErrorCodeProvider errorCode, String messageKey) {
        equals(actual, expected, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that two objects are equal.
     *
     * @param actual     the actual value
     * @param expected   the expected value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if values are not equal
     */
    public static void equals(Object actual, Object expected, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        equals(actual, expected, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that two objects are equal with custom exception factory.
     *
     * @param actual           the actual value
     * @param expected         the expected value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if values are not equal
     */
    public static void equals(Object actual, Object expected, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        equals(actual, expected, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that two objects are equal with custom exception factory.
     *
     * @param actual           the actual value
     * @param expected         the expected value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if values are not equal
     */
    public static void equals(Object actual, Object expected, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null ? expected != null : !actual.equals(expected)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that two objects are not equal.
     *
     * @param actual     the actual value
     * @param unexpected the unexpected value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if values are equal
     */
    public static void notEquals(Object actual, Object unexpected, ErrorCodeProvider errorCode, String messageKey) {
        notEquals(actual, unexpected, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that two objects are not equal.
     *
     * @param actual     the actual value
     * @param unexpected the unexpected value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if values are equal
     */
    public static void notEquals(Object actual, Object unexpected, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        notEquals(actual, unexpected, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that two objects are not equal with custom exception factory.
     *
     * @param actual           the actual value
     * @param unexpected       the unexpected value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if values are equal
     */
    public static void notEquals(Object actual, Object unexpected, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        notEquals(actual, unexpected, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that two objects are not equal with custom exception factory.
     *
     * @param actual           the actual value
     * @param unexpected       the unexpected value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if values are equal
     */
    public static void notEquals(Object actual, Object unexpected, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null ? unexpected == null : actual.equals(unexpected)) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    // ==================== Comparison Assertions ====================

    /**
     * Asserts that the first value is greater than the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if actual is not greater than threshold
     */
    public static <T extends Comparable<T>> void greaterThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey) {
        greaterThan(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that the first value is greater than the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if actual is not greater than threshold
     */
    public static <T extends Comparable<T>> void greaterThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        greaterThan(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that the first value is greater than the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if actual is not greater than threshold
     */
    public static <T extends Comparable<T>> void greaterThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        greaterThan(actual, threshold, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that the first value is greater than the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if actual is not greater than threshold
     */
    public static <T extends Comparable<T>> void greaterThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null || threshold == null || actual.compareTo(threshold) <= 0) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that the first value is less than the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if actual is not less than threshold
     */
    public static <T extends Comparable<T>> void lessThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey) {
        lessThan(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that the first value is less than the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if actual is not less than threshold
     */
    public static <T extends Comparable<T>> void lessThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        lessThan(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that the first value is less than the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if actual is not less than threshold
     */
    public static <T extends Comparable<T>> void lessThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        lessThan(actual, threshold, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that the first value is less than the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if actual is not less than threshold
     */
    public static <T extends Comparable<T>> void lessThan(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null || threshold == null || actual.compareTo(threshold) >= 0) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that the first value is greater than or equal to the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if actual is not greater than or equal to threshold
     */
    public static <T extends Comparable<T>> void greaterThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey) {
        greaterThanOrEqual(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that the first value is greater than or equal to the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if actual is not greater than or equal to threshold
     */
    public static <T extends Comparable<T>> void greaterThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        greaterThanOrEqual(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that the first value is greater than or equal to the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if actual is not greater than or equal to threshold
     */
    public static <T extends Comparable<T>> void greaterThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        greaterThanOrEqual(actual, threshold, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that the first value is greater than or equal to the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if actual is not greater than or equal to threshold
     */
    public static <T extends Comparable<T>> void greaterThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null || threshold == null || actual.compareTo(threshold) < 0) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    /**
     * Asserts that the first value is less than or equal to the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if actual is not less than or equal to threshold
     */
    public static <T extends Comparable<T>> void lessThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey) {
        lessThanOrEqual(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that the first value is less than or equal to the second value.
     *
     * @param actual     the actual value
     * @param threshold  the threshold value
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if actual is not less than or equal to threshold
     */
    public static <T extends Comparable<T>> void lessThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        lessThanOrEqual(actual, threshold, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that the first value is less than or equal to the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if actual is not less than or equal to threshold
     */
    public static <T extends Comparable<T>> void lessThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        lessThanOrEqual(actual, threshold, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that the first value is less than or equal to the second value with custom exception factory.
     *
     * @param actual           the actual value
     * @param threshold        the threshold value
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if actual is not less than or equal to threshold
     */
    public static <T extends Comparable<T>> void lessThanOrEqual(T actual, T threshold, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (actual == null || threshold == null || actual.compareTo(threshold) > 0) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }

    // ==================== Optional Assertions ====================

    /**
     * Asserts that an Optional contains a value and returns it.
     * Throws exception if Optional is empty.
     *
     * @param optional  the Optional to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param <T>        the type of the value
     * @return the value from Optional
     * @throws BeMacroException if Optional is empty
     */
    public static <T> T requirePresent(Optional<T> optional, ErrorCodeProvider errorCode, String messageKey) {
        return requirePresent(optional, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that an Optional contains a value and returns it.
     * Throws exception if Optional is empty.
     *
     * @param optional   the Optional to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @param <T>        the type of the value
     * @return the value from Optional
     * @throws BeMacroException if Optional is empty
     */
    public static <T> T requirePresent(Optional<T> optional, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        return requirePresent(optional, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that an Optional contains a value and returns it with custom exception factory.
     * Throws exception if Optional is empty.
     *
     * @param optional         the Optional to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param <T>              the type of the value
     * @return the value from Optional
     * @throws BeMacroException if Optional is empty
     */
    public static <T> T requirePresent(Optional<T> optional, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        return requirePresent(optional, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that an Optional contains a value and returns it with custom exception factory.
     * Throws exception if Optional is empty.
     *
     * @param optional         the Optional to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @param <T>              the type of the value
     * @return the value from Optional
     * @throws BeMacroException if Optional is empty
     */
    public static <T> T requirePresent(Optional<T> optional, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (optional == null || optional.isEmpty()) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
        return optional.get();
    }

    // ==================== State Assertion ====================

    /**
     * Asserts that a state condition is true.
     * This is a general-purpose state check method.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @throws BeMacroException if condition is false
     */
    public static void state(boolean condition, ErrorCodeProvider errorCode, String messageKey) {
        state(condition, errorCode, messageKey, DEFAULT_FACTORY);
    }

    /**
     * Asserts that a state condition is true.
     * This is a general-purpose state check method.
     *
     * @param condition  the condition to check
     * @param errorCode  the error code provider
     * @param messageKey the message key for localization
     * @param params     optional message parameters
     * @throws BeMacroException if condition is false
     */
    public static void state(boolean condition, ErrorCodeProvider errorCode, String messageKey, Object... params) {
        state(condition, errorCode, messageKey, DEFAULT_FACTORY, params);
    }

    /**
     * Asserts that a state condition is true with custom exception factory.
     * This is a general-purpose state check method.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @throws BeMacroException if condition is false
     */
    public static void state(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory) {
        state(condition, errorCode, messageKey, exceptionFactory, (Object[]) null);
    }

    /**
     * Asserts that a state condition is true with custom exception factory.
     * This is a general-purpose state check method.
     *
     * @param condition        the condition to check
     * @param errorCode        the error code provider
     * @param messageKey       the message key for localization
     * @param exceptionFactory the factory to create the exception
     * @param params           optional message parameters
     * @throws BeMacroException if condition is false
     */
    public static void state(boolean condition, ErrorCodeProvider errorCode, String messageKey, ExceptionFactory exceptionFactory, Object... params) {
        if (!condition) {
            throw exceptionFactory.create(errorCode, messageKey, params);
        }
    }
}
