package com.bemacro.query.core;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * Fluent API builder for creating type-safe queries.
 * Provides method chaining for building complex queries.
 *
 * @param <T> Entity type
 */
public class QueryBuilder<T> {

    private Predicate rootPredicate;

    private QueryBuilder() {
        this.rootPredicate = null;
    }

    /**
     * Create a new QueryBuilder instance.
     */
    public static <T> QueryBuilder<T> create() {
        return new QueryBuilder<>();
    }

    /**
     * Start a WHERE clause with a field predicate.
     */
    public FieldQueryBuilder<T> where(String fieldName) {
        return new FieldQueryBuilder<>(this, fieldName);
    }

    /**
     * Add an AND predicate.
     */
    public FieldQueryBuilder<T> and(String fieldName) {
        Assert.requireState(rootPredicate != null, ErrorCode.INTERNAL_ERROR, "error.queryBuilderAndBeforeWhere");
        return new FieldQueryBuilder<>(this, fieldName, true);
    }

    /**
     * Add an OR predicate.
     */
    public FieldQueryBuilder<T> or(String fieldName) {
        Assert.requireState(rootPredicate != null, ErrorCode.INTERNAL_ERROR, "error.queryBuilderOrBeforeWhere");
        return new FieldQueryBuilder<>(this, fieldName, false);
    }

    /**
     * Add a nested query with AND.
     */
    public QueryBuilder<T> and(Query<T> query) {
        if (rootPredicate == null) {
            rootPredicate = query.getPredicate();
        } else {
            rootPredicate = LogicalPredicate.and(rootPredicate, query.getPredicate());
        }
        return this;
    }

    /**
     * Add a nested query with OR.
     */
    public QueryBuilder<T> or(Query<T> query) {
        if (rootPredicate == null) {
            rootPredicate = query.getPredicate();
        } else {
            rootPredicate = LogicalPredicate.or(rootPredicate, query.getPredicate());
        }
        return this;
    }

    /**
     * Build the final query.
     */
    public Query<T> build() {
        return new DefaultQuery<>(rootPredicate);
    }

    /**
     * Internal method to add a predicate.
     */
    void addPredicate(Predicate predicate, boolean isAnd) {
        if (rootPredicate == null) {
            rootPredicate = predicate;
        } else {
            if (isAnd) {
                rootPredicate = LogicalPredicate.and(rootPredicate, predicate);
            } else {
                rootPredicate = LogicalPredicate.or(rootPredicate, predicate);
            }
        }
    }

    /**
     * Fluent builder for field predicates.
     */
    public static class FieldQueryBuilder<T> {
        private final QueryBuilder<T> parent;
        private final String fieldName;
        private final boolean isAnd;

        FieldQueryBuilder(QueryBuilder<T> parent, String fieldName) {
            this(parent, fieldName, true);
        }

        FieldQueryBuilder(QueryBuilder<T> parent, String fieldName, boolean isAnd) {
            this.parent = parent;
            this.fieldName = fieldName;
            this.isAnd = isAnd;
        }

        public QueryBuilder<T> eq(Object value) {
            parent.addPredicate(FieldPredicate.equals(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> ne(Object value) {
            parent.addPredicate(FieldPredicate.notEquals(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> greaterThan(Comparable<?> value) {
            parent.addPredicate(FieldPredicate.greaterThan(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> greaterThanOrEqual(Comparable<?> value) {
            parent.addPredicate(FieldPredicate.greaterThanOrEqual(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> lessThan(Comparable<?> value) {
            parent.addPredicate(FieldPredicate.lessThan(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> lessThanOrEqual(Comparable<?> value) {
            parent.addPredicate(FieldPredicate.lessThanOrEqual(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> between(Comparable<?> min, Comparable<?> max) {
            parent.addPredicate(FieldPredicate.between(fieldName, min, max), isAnd);
            return parent;
        }

        public QueryBuilder<T> in(Object... values) {
            parent.addPredicate(FieldPredicate.in(fieldName, Arrays.asList(values)), isAnd);
            return parent;
        }

        public QueryBuilder<T> in(List<Object> values) {
            parent.addPredicate(FieldPredicate.in(fieldName, values), isAnd);
            return parent;
        }

        public QueryBuilder<T> notIn(Object... values) {
            parent.addPredicate(FieldPredicate.notIn(fieldName, Arrays.asList(values)), isAnd);
            return parent;
        }

        public QueryBuilder<T> notIn(List<Object> values) {
            parent.addPredicate(FieldPredicate.notIn(fieldName, values), isAnd);
            return parent;
        }

        public QueryBuilder<T> isNull() {
            parent.addPredicate(FieldPredicate.isNull(fieldName), isAnd);
            return parent;
        }

        public QueryBuilder<T> isNotNull() {
            parent.addPredicate(FieldPredicate.isNotNull(fieldName), isAnd);
            return parent;
        }

        public QueryBuilder<T> contains(String value) {
            parent.addPredicate(FieldPredicate.contains(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> startsWith(String value) {
            parent.addPredicate(FieldPredicate.startsWith(fieldName, value), isAnd);
            return parent;
        }

        public QueryBuilder<T> endsWith(String value) {
            parent.addPredicate(FieldPredicate.endsWith(fieldName, value), isAnd);
            return parent;
        }
    }
}
