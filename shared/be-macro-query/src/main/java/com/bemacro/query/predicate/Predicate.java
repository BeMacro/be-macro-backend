package com.bemacro.query.predicate;

/**
 * Base interface for all query predicates.
 * Predicates represent conditions that can be combined using logical operators.
 */
public interface Predicate {

    /**
     * Get the type of this predicate.
     *
     * @return predicate type
     */
    PredicateType getType();

    /**
     * Predicate types.
     */
    enum PredicateType {
        FIELD,
        LOGICAL,
        COMPOSITE,
        /** EXISTS / NOT EXISTS subquery. */
        SUBQUERY
    }
}
