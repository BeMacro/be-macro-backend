package com.bemacro.query.predicate;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Predicate for logical operations (AND, OR, NOT).
 * Combines multiple predicates using logical operators.
 */
@Getter
@Builder
public class LogicalPredicate implements Predicate {

    private final LogicalOperator operator;
    private final List<Predicate> predicates;

    @Override
    public PredicateType getType() {
        return PredicateType.LOGICAL;
    }

    /**
     * Create an AND predicate.
     */
    public static LogicalPredicate and(Predicate... predicates) {
        return LogicalPredicate.builder()
                .operator(LogicalOperator.AND)
                .predicates(List.of(predicates))
                .build();
    }

    /**
     * Create an AND predicate from a list.
     */
    public static LogicalPredicate and(List<Predicate> predicates) {
        return LogicalPredicate.builder()
                .operator(LogicalOperator.AND)
                .predicates(predicates)
                .build();
    }

    /**
     * Create an OR predicate.
     */
    public static LogicalPredicate or(Predicate... predicates) {
        return LogicalPredicate.builder()
                .operator(LogicalOperator.OR)
                .predicates(List.of(predicates))
                .build();
    }

    /**
     * Create an OR predicate from a list.
     */
    public static LogicalPredicate or(List<Predicate> predicates) {
        return LogicalPredicate.builder()
                .operator(LogicalOperator.OR)
                .predicates(predicates)
                .build();
    }

    /**
     * Create a NOT predicate.
     */
    public static LogicalPredicate not(Predicate predicate) {
        return LogicalPredicate.builder()
                .operator(LogicalOperator.NOT)
                .predicates(List.of(predicate))
                .build();
    }
}
