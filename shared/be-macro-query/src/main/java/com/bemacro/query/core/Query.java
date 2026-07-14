package com.bemacro.query.core;

import com.bemacro.query.predicate.Predicate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Represents a type-safe, composable query.
 * Can be converted to JPA Specification for execution.
 *
 * @param <T> Entity type
 */
public interface Query<T> {

    /**
     * Get the root predicate of this query.
     *
     * @return root predicate, or null if query is empty
     */
    Predicate getPredicate();

    /**
     * Convert this query to a JPA Specification.
     *
     * @return JPA Specification equivalent
     */
    Specification<T> toSpecification();

    /**
     * Check if this query is empty (no predicates).
     *
     * @return true if query has no predicates
     */
    boolean isEmpty();
}
