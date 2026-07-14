package com.bemacro.query.specification;

import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.query.predicate.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts Query predicates to JPA Specifications.
 */
public class SpecificationConverter {

    @SuppressWarnings("rawtypes")
    private static final JpaSpecification NULL_SPEC = (root, query, criteriaBuilder) -> null;

    /**
     * Convert a predicate to a JPA Specification (be-macro-query type).
     */
    @SuppressWarnings("unchecked")
    public <T> JpaSpecification<T> toSpecification(com.bemacro.query.predicate.Predicate predicate) {
        if (predicate == null) {
            return (JpaSpecification<T>) NULL_SPEC;
        }
        return (root, query, criteriaBuilder) ->
                convertPredicate(predicate, root, query, criteriaBuilder);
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
            case SUBQUERY:
                return convertExistsSubqueryPredicate((ExistsSubqueryPredicate) predicate, root, query, cb);
            case COMPOSITE:
                throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "error.compositePredicateNotSupported");
            default:
                throw new BusinessException(ErrorCode.BAD_REQUEST, "error.unknownPredicateType", predicate.getType());
        }
    }

    /**
     * Convert ExistsSubqueryPredicate to JPA EXISTS / NOT EXISTS subquery.
     */
    private jakarta.persistence.criteria.Predicate convertExistsSubqueryPredicate(
            ExistsSubqueryPredicate predicate,
            Root<?> outerRoot,
            CriteriaQuery<?> query,
            CriteriaBuilder cb) {

        Subquery<Long> sq = query.subquery(Long.class);
        Root<?> subqueryRoot = sq.from(predicate.getSubqueryEntityClass());
        sq.select(subqueryRoot.get("id"));

        List<jakarta.persistence.criteria.Predicate> sqPredicates = new ArrayList<>();

        for (CorrelationPair corr : predicate.getCorrelations()) {
            sqPredicates.add(cb.equal(
                    outerRoot.get(corr.getRootFieldName()),
                    subqueryRoot.get(corr.getSubqueryFieldName())));
        }

        for (com.bemacro.query.predicate.Predicate p : predicate.getSubqueryWhere()) {
            jakarta.persistence.criteria.Predicate jp = convertPredicate(p, subqueryRoot, query, cb);
            if (jp != null) {
                sqPredicates.add(jp);
            }
        }

        sq.where(cb.and(sqPredicates.toArray(new jakarta.persistence.criteria.Predicate[0])));

        return predicate.isNotExists()
                ? cb.not(cb.exists(sq))
                : cb.exists(sq);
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
        Assert.requireState(operator != null, ErrorCode.BAD_REQUEST, "error.fieldPredicateOperatorRequired");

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
                Assert.requireState(values != null && values.size() == 2, ErrorCode.BAD_REQUEST, "error.betweenRequiresTwoValues");
                return cb.between((Path<Comparable>) field,
                        (Comparable) values.get(0),
                        (Comparable) values.get(1));

            case IN:
                List<Object> inValues = fieldPredicate.getValues();
                if (CollectionUtils.isEmpty(inValues)) {
                    return cb.conjunction(); // Always true
                }
                return field.in(inValues);

            case NOT_IN:
                List<Object> notInValues = fieldPredicate.getValues();
                if (CollectionUtils.isEmpty(notInValues)) {
                    return cb.conjunction(); // Always true
                }
                return cb.not(field.in(notInValues));

            case IS_NULL:
                return cb.isNull(field);

            case IS_NOT_NULL:
                return cb.isNotNull(field);

            default:
                throw new BusinessException(ErrorCode.BAD_REQUEST, "error.unsupportedComparisonOperator", operator);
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
                throw new BusinessException(ErrorCode.BAD_REQUEST, "error.unsupportedStringOperator", operator);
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
        if (CollectionUtils.isEmpty(predicates)) {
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
                Assert.requireState(predicates.size() == 1, ErrorCode.BAD_REQUEST, "error.notRequiresExactlyOnePredicate");
                jakarta.persistence.criteria.Predicate notPredicate = convertPredicate(
                        predicates.get(0), root, query, cb);
                return cb.not(notPredicate);

            default:
                throw new BusinessException(ErrorCode.BAD_REQUEST, "error.unsupportedLogicalOperator", operator);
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
