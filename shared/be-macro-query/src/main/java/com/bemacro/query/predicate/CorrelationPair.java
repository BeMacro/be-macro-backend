package com.bemacro.query.predicate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Correlates an outer root field with a subquery root field (e.g. outer.sha = subquery.commitSha).
 */
@Getter
@RequiredArgsConstructor
public class CorrelationPair {

    /** Field on the outer (main) query root. */
    private final String rootFieldName;

    /** Field on the subquery root. */
    private final String subqueryFieldName;

    public static CorrelationPair of(String rootFieldName, String subqueryFieldName) {
        return new CorrelationPair(rootFieldName, subqueryFieldName);
    }
}
