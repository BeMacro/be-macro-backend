package com.bemacro.query.predicate;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Predicate for field-based conditions.
 * Represents conditions like "field = value", "field > value", etc.
 */
@Getter
@Builder
public class FieldPredicate implements Predicate {

    private final String fieldName;
    private final ComparisonOperator operator;
    private final Object value;
    private final List<Object> values; // For IN, NOT_IN, BETWEEN
    private final StringOperator stringOperator; // For string operations

    @Override
    public PredicateType getType() {
        return PredicateType.FIELD;
    }

    /**
     * Create an equals predicate.
     */
    public static FieldPredicate equals(String fieldName, Object value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.EQUALS)
                .value(value)
                .build();
    }

    /**
     * Create a not equals predicate.
     */
    public static FieldPredicate notEquals(String fieldName, Object value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.NOT_EQUALS)
                .value(value)
                .build();
    }

    /**
     * Create a greater than predicate.
     */
    public static FieldPredicate greaterThan(String fieldName, Comparable<?> value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.GREATER_THAN)
                .value(value)
                .build();
    }

    /**
     * Create a greater than or equal predicate.
     */
    public static FieldPredicate greaterThanOrEqual(String fieldName, Comparable<?> value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.GREATER_THAN_OR_EQUAL)
                .value(value)
                .build();
    }

    /**
     * Create a less than predicate.
     */
    public static FieldPredicate lessThan(String fieldName, Comparable<?> value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.LESS_THAN)
                .value(value)
                .build();
    }

    /**
     * Create a less than or equal predicate.
     */
    public static FieldPredicate lessThanOrEqual(String fieldName, Comparable<?> value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.LESS_THAN_OR_EQUAL)
                .value(value)
                .build();
    }

    /**
     * Create a between predicate.
     */
    public static FieldPredicate between(String fieldName, Comparable<?> min, Comparable<?> max) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.BETWEEN)
                .values(List.of(min, max))
                .build();
    }

    /**
     * Create an IN predicate.
     */
    public static FieldPredicate in(String fieldName, List<Object> values) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.IN)
                .values(values)
                .build();
    }

    /**
     * Create a NOT IN predicate.
     */
    public static FieldPredicate notIn(String fieldName, List<Object> values) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.NOT_IN)
                .values(values)
                .build();
    }

    /**
     * Create an IS NULL predicate.
     */
    public static FieldPredicate isNull(String fieldName) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.IS_NULL)
                .build();
    }

    /**
     * Create an IS NOT NULL predicate.
     */
    public static FieldPredicate isNotNull(String fieldName) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .operator(ComparisonOperator.IS_NOT_NULL)
                .build();
    }

    /**
     * Create a contains predicate (for strings).
     */
    public static FieldPredicate contains(String fieldName, String value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .stringOperator(StringOperator.CONTAINS)
                .value(value)
                .build();
    }

    /**
     * Create a starts with predicate (for strings).
     */
    public static FieldPredicate startsWith(String fieldName, String value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .stringOperator(StringOperator.STARTS_WITH)
                .value(value)
                .build();
    }

    /**
     * Create an ends with predicate (for strings).
     */
    public static FieldPredicate endsWith(String fieldName, String value) {
        return FieldPredicate.builder()
                .fieldName(fieldName)
                .stringOperator(StringOperator.ENDS_WITH)
                .value(value)
                .build();
    }
}
