package com.bemacro.query.specification;

import com.bemacro.query.predicate.*;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Converts Query predicates to JPA Specifications.
 */
public class SpecificationConverter {

    /**
     * Convert a predicate to a JPA Specification.
     */
    public <T> Specification<T> toSpecification(com.bemacro.query.predicate.Predicate predicate) {
        if (predicate == null) {
            return Specification.where(null);
        }

        return (root, query, criteriaBuilder) -> convertPredicate(predicate, root, query, criteriaBuilder);
    }

    /**
     * Convert a predicate to a JPA Predicate.
     */
    private jakarta.persistence.criteria.Predicate convertPredicate(
            com.bemacro.query.predicate.Predicate predicate,
            Root<?> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb) {

        if (predicate == null) {
            return null;
        }

        switch (predicate.getType()) {
            case FIELD:
                return convertFieldPredicate((FieldPredicate) predicate, root, cb);
            case LOGICAL:
                return convertLogicalPredicate((LogicalPredicate) predicate, root, query, cb);
            case COMPOSITE:
                throw new IllegalArgumentException("COMPOSITE predicate type not yet supported");
            default:
                throw new IllegalArgumentException("Unknown predicate type: " + predicate.getType());
        }
    }

    /**
     * Convert a FieldPredicate to a JPA Predicate.
     */
    private jakarta.persistence.criteria.Predicate convertFieldPredicate(
            FieldPredicate fieldPredicate,
            Root<?> root,
            CriteriaBuilder cb) {

        String fieldName = fieldPredicate.getFieldName();
        Path<?> field = getFieldPath(root, fieldName);

        // Handle string operators first
        if (fieldPredicate.getStringOperator() != null) {
            return convertStringPredicate(fieldPredicate, field, cb);
        }

        // Handle comparison operators
        ComparisonOperator operator = fieldPredicate.getOperator();
        if (operator == null) {
            throw new IllegalArgumentException("FieldPredicate must have either operator or stringOperator");
        }

        switch (operator) {
            case EQUALS:
                return cb.equal(field, fieldPredicate.getValue());

            case NOT_EQUALS:
                return cb.notEqual(field, fieldPredicate.getValue());

            case GREATER_THAN:
                return cb.greaterThan((Path<Comparable>) field, (Comparable) fieldPredicate.getValue());

            case GREATER_THAN_OR_EQUAL:
                return cb.greaterThanOrEqualTo((Path<Comparable>) field, (Comparable) fieldPredicate.getValue());

            case LESS_THAN:
                return cb.lessThan((Path<Comparable>) field, (Comparable) fieldPredicate.getValue());

            case LESS_THAN_OR_EQUAL:
                return cb.lessThanOrEqualTo((Path<Comparable>) field, (Comparable) fieldPredicate.getValue());

            case BETWEEN:
                List<Object> values = fieldPredicate.getValues();
                if (values == null || values.size() != 2) {
                    throw new IllegalArgumentException("BETWEEN requires exactly 2 values");
                }
                return cb.between((Path<Comparable>) field,
                        (Comparable) values.get(0),
                        (Comparable) values.get(1));

            case IN:
                List<Object> inValues = fieldPredicate.getValues();
                if (inValues == null || inValues.isEmpty()) {
                    return cb.conjunction(); // Always true
                }
                return field.in(inValues);

            case NOT_IN:
                List<Object> notInValues = fieldPredicate.getValues();
                if (notInValues == null || notInValues.isEmpty()) {
                    return cb.conjunction(); // Always true
                }
                return cb.not(field.in(notInValues));

            case IS_NULL:
                return cb.isNull(field);

            case IS_NOT_NULL:
                return cb.isNotNull(field);

            default:
                throw new IllegalArgumentException("Unsupported comparison operator: " + operator);
        }
    }

    /**
     * Convert a string predicate to a JPA Predicate.
     */
    private jakarta.persistence.criteria.Predicate convertStringPredicate(
            FieldPredicate fieldPredicate,
            Path<?> field,
            CriteriaBuilder cb) {

        StringOperator operator = fieldPredicate.getStringOperator();
        String value = (String) fieldPredicate.getValue();

        if (value == null) {
            return cb.conjunction(); // Always true if value is null
        }

        Path<String> stringField = (Path<String>) field;
        String lowerValue = value.toLowerCase();

        switch (operator) {
            case CONTAINS:
                return cb.like(cb.lower(stringField), "%" + lowerValue + "%");

            case STARTS_WITH:
                return cb.like(cb.lower(stringField), lowerValue + "%");

            case ENDS_WITH:
                return cb.like(cb.lower(stringField), "%" + lowerValue);

            case EQUALS_IGNORE_CASE:
                return cb.equal(cb.lower(stringField), lowerValue);

            case MATCHES:
                return cb.like(stringField, value);

            default:
                throw new IllegalArgumentException("Unsupported string operator: " + operator);
        }
    }

    /**
     * Convert a LogicalPredicate to a JPA Predicate.
     */
    private jakarta.persistence.criteria.Predicate convertLogicalPredicate(
            LogicalPredicate logicalPredicate,
            Root<?> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb) {

        List<com.bemacro.query.predicate.Predicate> predicates = logicalPredicate.getPredicates();
        if (predicates == null || predicates.isEmpty()) {
            return cb.conjunction(); // Always true
        }

        LogicalOperator operator = logicalPredicate.getOperator();

        switch (operator) {
            case AND:
                jakarta.persistence.criteria.Predicate[] andPredicates = predicates.stream()
                        .map(p -> convertPredicate(p, root, query, cb))
                        .filter(p -> p != null)
                        .toArray(jakarta.persistence.criteria.Predicate[]::new);
                return cb.and(andPredicates);

            case OR:
                jakarta.persistence.criteria.Predicate[] orPredicates = predicates.stream()
                        .map(p -> convertPredicate(p, root, query, cb))
                        .filter(p -> p != null)
                        .toArray(jakarta.persistence.criteria.Predicate[]::new);
                return cb.or(orPredicates);

            case NOT:
                if (predicates.size() != 1) {
                    throw new IllegalArgumentException("NOT requires exactly one predicate");
                }
                jakarta.persistence.criteria.Predicate notPredicate = convertPredicate(
                        predicates.get(0), root, query, cb);
                return cb.not(notPredicate);

            default:
                throw new IllegalArgumentException("Unsupported logical operator: " + operator);
        }
    }

    /**
     * Get field path, handling nested fields (e.g., "author.email").
     */
    private Path<?> getFieldPath(Root<?> root, String fieldName) {
        String[] parts = fieldName.split("\\.");
        Path<?> path = root;

        for (String part : parts) {
            path = path.get(part);
        }

        return path;
    }
}
