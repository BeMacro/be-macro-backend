package com.bemacro.query.predicate;

/**
 * String operators for text field predicates.
 */
public enum StringOperator {
    CONTAINS("CONTAINS"),
    STARTS_WITH("STARTS WITH"),
    ENDS_WITH("ENDS WITH"),
    EQUALS_IGNORE_CASE("EQUALS (ignore case)"),
    MATCHES("MATCHES");

    private final String description;

    StringOperator(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
