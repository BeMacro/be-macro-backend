package com.bemacro.git.infrastructure.adapter.persistence.specification;

import com.bemacro.git.domain.constant.PullRequestField;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;
import com.bemacro.query.specification.JpaSpecification;
import com.bemacro.query.specification.SpecificationConverter;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds JPA Specification for PullRequest from {@link PullRequestFilterCriteria}.
 * Uses be-macro-query {@link JpaSpecification} (same as {@link CommitSpecificationFactory}).
 */
public final class PullRequestSpecificationFactory {

    private static final SpecificationConverter CONVERTER = new SpecificationConverter();

    private PullRequestSpecificationFactory() {
    }

    public static JpaSpecification<PullRequestJpaEntity> toSpecification(PullRequestFilterCriteria criteria) {
        if (criteria == null || criteria.getDevelopmentAnalysisId() == null) {
            return CONVERTER.toSpecification(null);
        }
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(FieldPredicate.equals(PullRequestField.DEVELOPMENT_ANALYSIS_ID.getCode(), criteria.getDevelopmentAnalysisId()));

        if (criteria.getTargetRepoFullName() != null && !criteria.getTargetRepoFullName().isBlank()) {
            predicates.add(FieldPredicate.equals(PullRequestField.TARGET_REPO_FULL_NAME.getCode(), criteria.getTargetRepoFullName()));
        }
        if (criteria.getTargetRepoFullNamePrefix() != null && !criteria.getTargetRepoFullNamePrefix().isBlank()) {
            predicates.add(FieldPredicate.startsWith(PullRequestField.TARGET_REPO_FULL_NAME.getCode(), criteria.getTargetRepoFullNamePrefix()));
        }
        if (criteria.getState() != null) {
            predicates.add(FieldPredicate.equals(PullRequestField.STATE.getCode(), criteria.getState()));
        }
        if (criteria.getCreatedAtFrom() != null) {
            predicates.add(FieldPredicate.greaterThanOrEqual(PullRequestField.CREATED_AT.getCode(), criteria.getCreatedAtFrom()));
        }
        if (criteria.getCreatedAtTo() != null) {
            predicates.add(FieldPredicate.lessThanOrEqual(PullRequestField.CREATED_AT.getCode(), criteria.getCreatedAtTo()));
        }
        if (criteria.getUpdatedAtAfter() != null) {
            predicates.add(FieldPredicate.greaterThan(PullRequestField.UPDATED_AT.getCode(), criteria.getUpdatedAtAfter()));
        }

        Predicate root = predicates.size() == 1
                ? predicates.getFirst()
                : LogicalPredicate.and(predicates);
        return CONVERTER.toSpecification(root);
    }
}
