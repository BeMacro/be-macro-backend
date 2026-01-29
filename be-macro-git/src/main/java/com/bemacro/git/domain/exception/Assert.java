package com.bemacro.git.domain.exception;

import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ValidationException;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Assert utility class for precondition validation in Git module.
 * Provides type-safe assertion methods that throw appropriate exceptions.
 *
 * <p>All methods throw {@link ValidationException} or {@link GitException}
 * when assertions fail, following the exception module pattern.</p>
 *
 * <p>Example usage:</p>
 * <pre>
 * Assert.notNull(commit, "Commit cannot be null");
 * Assert.isTrue(sha.length() == 40, "Invalid SHA length");
 * Assert.notEmpty(repositories, "Repository list cannot be empty");
 * </pre>
 *
 * @author Ömer Karabaş
 */
public final class Assert {

    private Assert() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Asserts that an object is not null.
     *
     * @param object  the object to check
     * @param message the error message
     * @throws ValidationException if object is null
     */
    public static void notNull(Object object, String message) {
        if (object == null) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that an object is not null with field name.
     *
     * @param object  the object to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if object is null
     */
    public static void notNull(Object object, String field, String message) {
        if (object == null) {
            throw new ValidationException(field, message);
        }
    }

    /**
     * Asserts that a string is not null or blank.
     *
     * @param value   the string to check
     * @param message the error message
     * @throws ValidationException if value is null or blank
     */
    public static void notBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a string is not null or blank with field name.
     *
     * @param value   the string to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if value is null or blank
     */
    public static void notBlank(String value, String field, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a collection is not null or empty.
     *
     * @param collection the collection to check
     * @param message    the error message
     * @throws ValidationException if collection is null or empty
     */
    public static void notEmpty(Collection<?> collection, String message) {
        if (collection == null || collection.isEmpty()) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a collection is not null or empty with field name.
     *
     * @param collection the collection to check
     * @param field      the field name
     * @param message    the error message
     * @throws ValidationException if collection is null or empty
     */
    public static void notEmpty(Collection<?> collection, String field, String message) {
        if (collection == null || collection.isEmpty()) {
            throw new ValidationException(field, message);
        }
    }

    /**
     * Asserts that a map is not null or empty.
     *
     * @param map     the map to check
     * @param message the error message
     * @throws ValidationException if map is null or empty
     */
    public static void notEmpty(Map<?, ?> map, String message) {
        if (map == null || map.isEmpty()) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a condition is true.
     *
     * @param condition the condition to check
     * @param message   the error message
     * @throws ValidationException if condition is false
     */
    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a condition is true with field name.
     *
     * @param condition the condition to check
     * @param field     the field name
     * @param message   the error message
     * @throws ValidationException if condition is false
     */
    public static void isTrue(boolean condition, String field, String message) {
        if (!condition) {
            throw new ValidationException(field, message);
        }
    }

    /**
     * Asserts that a condition is false.
     *
     * @param condition the condition to check
     * @param message   the error message
     * @throws ValidationException if condition is true
     */
    public static void isFalse(boolean condition, String message) {
        if (condition) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a number is positive (greater than zero).
     *
     * @param value   the number to check
     * @param message the error message
     * @throws ValidationException if value is not positive
     */
    public static void isPositive(int value, String message) {
        if (value <= 0) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a number is positive (greater than zero) with field name.
     *
     * @param value   the number to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if value is not positive
     */
    public static void isPositive(int value, String field, String message) {
        if (value <= 0) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a number is positive (greater than zero).
     *
     * @param value   the number to check
     * @param message the error message
     * @throws ValidationException if value is not positive
     */
    public static void isPositive(long value, String message) {
        if (value <= 0) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a number is positive (greater than zero) with field name.
     *
     * @param value   the number to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if value is not positive
     */
    public static void isPositive(long value, String field, String message) {
        if (value <= 0) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a number is non-negative (greater than or equal to zero).
     *
     * @param value   the number to check
     * @param message the error message
     * @throws ValidationException if value is negative
     */
    public static void isNonNegative(int value, String message) {
        if (value < 0) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a number is non-negative (greater than or equal to zero) with field name.
     *
     * @param value   the number to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if value is negative
     */
    public static void isNonNegative(int value, String field, String message) {
        if (value < 0) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a UUID is not null.
     *
     * @param uuid    the UUID to check
     * @param message the error message
     * @throws ValidationException if UUID is null
     */
    public static void notNull(UUID uuid, String message) {
        if (uuid == null) {
            throw new ValidationException(message);
        }
    }

    /**
     * Asserts that a UUID is not null with field name.
     *
     * @param uuid    the UUID to check
     * @param field   the field name
     * @param message the error message
     * @throws ValidationException if UUID is null
     */
    public static void notNull(UUID uuid, String field, String message) {
        if (uuid == null) {
            throw new ValidationException(field, message);
        }
    }

    /**
     * Asserts that a string has a specific length.
     *
     * @param value     the string to check
     * @param length    the expected length
     * @param field     the field name
     * @param message   the error message
     * @throws ValidationException if length doesn't match
     */
    public static void hasLength(String value, int length, String field, String message) {
        if (value == null || value.length() != length) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a string has minimum length.
     *
     * @param value       the string to check
     * @param minLength   the minimum length
     * @param field       the field name
     * @param message     the error message
     * @throws ValidationException if length is less than minimum
     */
    public static void hasMinLength(String value, int minLength, String field, String message) {
        if (value == null || value.length() < minLength) {
            throw new ValidationException(field, message, value);
        }
    }

    /**
     * Asserts that a string matches a pattern (using contains).
     *
     * @param value     the string to check
     * @param pattern   the pattern to match
     * @param field     the field name
     * @param message   the error message
     * @throws ValidationException if pattern doesn't match
     */
    public static void matches(String value, String pattern, String field, String message) {
        if (value == null || !value.contains(pattern)) {
            throw new ValidationException(field, message, value);
        }
    }
}
