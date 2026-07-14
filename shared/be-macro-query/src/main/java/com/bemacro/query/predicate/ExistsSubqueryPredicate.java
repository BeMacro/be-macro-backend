package com.bemacro.query.predicate;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Predicate for EXISTS or NOT EXISTS subquery.
 * Subquery is: SELECT 1 FROM subqueryEntity WHERE (rootField = subqueryField for each correlation) AND (subqueryWhere).
 */
@Getter
@Builder
public class ExistsSubqueryPredicate implements Predicate {

    /** Entity class for the subquery (e.g. ExcludedCommit.class). */
    private final Class<?> subqueryEntityClass;

    /** Pairs of (outer root field, subquery root field) for correlation. */
    private final List<CorrelationPair> correlations;

    /** Predicates applied to the subquery root (e.g. analysisId = x or analysisId IN list). */
    private final List<Predicate> subqueryWhere;

    /** When true, generate NOT EXISTS; otherwise EXISTS. */
    private final boolean notExists;

    @Override
    public PredicateType getType() {
        return PredicateType.SUBQUERY;
    }

    /**
     * EXISTS subquery.
     */
    public static ExistsSubqueryPredicate exists(Class<?> subqueryEntityClass,
                                                List<CorrelationPair> correlations,
                                                List<Predicate> subqueryWhere) {
        return ExistsSubqueryPredicate.builder()
                .subqueryEntityClass(subqueryEntityClass)
                .correlations(correlations)
                .subqueryWhere(subqueryWhere != null ? subqueryWhere : List.of())
                .notExists(false)
                .build();
    }

    /**
     * NOT EXISTS subquery.
     */
    public static ExistsSubqueryPredicate notExists(Class<?> subqueryEntityClass,
                                                   List<CorrelationPair> correlations,
                                                   List<Predicate> subqueryWhere) {
        return ExistsSubqueryPredicate.builder()
                .subqueryEntityClass(subqueryEntityClass)
                .correlations(correlations)
                .subqueryWhere(subqueryWhere != null ? subqueryWhere : List.of())
                .notExists(true)
                .build();
    }
}
