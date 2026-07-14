package com.bemacro.git.infrastructure.adapter.persistence.specification;

import com.bemacro.git.domain.constant.CommitField;
import com.bemacro.git.domain.constant.ExcludedCommitField;
import com.bemacro.git.infrastructure.adapter.persistence.entity.ExcludedCommitJpaEntity;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.query.predicate.CorrelationPair;
import com.bemacro.query.predicate.ExistsSubqueryPredicate;
import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;
import com.bemacro.query.specification.JpaSpecification;
import com.bemacro.query.specification.SpecificationConverter;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Builds JPA Specification from {@link CommitFilterCriteria}.
 * Standard: be-macro-query (Predicate + SpecificationConverter), including
 * EXISTS/NOT EXISTS subquery.
 * Extension: raw Jakarta only for JSONB author email (path not supported by
 * query yet).
 */
public final class CommitSpecificationFactory {

    private static final SpecificationConverter CONVERTER = new SpecificationConverter();

    private CommitSpecificationFactory() {
    }

    public static JpaSpecification<CommitJpaEntity> toSpecification(CommitFilterCriteria criteria) {
        if (criteria == null) {
            return CONVERTER.toSpecification(null);
        }

        List<Predicate> predicates = new ArrayList<>();

        // --- be-macro-query: standard predicates ---
        if (CollectionUtils.isNotEmpty(criteria.getDevelopmentAnalysisIds())) {
            predicates.add(FieldPredicate.in(CommitField.DEVELOPMENT_ANALYSIS_ID.getCode(),
                    new ArrayList<>(criteria.getDevelopmentAnalysisIds())));
        } else if (criteria.getDevelopmentAnalysisId() != null) {
            predicates.add(FieldPredicate.equals(CommitField.DEVELOPMENT_ANALYSIS_ID.getCode(),
                    criteria.getDevelopmentAnalysisId()));
        }

        if (CollectionUtils.isNotEmpty(criteria.getRepositoryFullNames())) {
            predicates.add(FieldPredicate.in(CommitField.REPOSITORY_FULL_NAME.getCode(),
                    new ArrayList<>(criteria.getRepositoryFullNames())));
        } else if (StringUtils.isNotBlank(criteria.getRepositoryFullName())) {
            predicates.add(FieldPredicate.equals(CommitField.REPOSITORY_FULL_NAME.getCode(),
                    criteria.getRepositoryFullName()));
        } else if (StringUtils.isNotBlank(criteria.getRepositoryFullNamePrefix())) {
            predicates.add(FieldPredicate.startsWith(CommitField.REPOSITORY_FULL_NAME.getCode(),
                    criteria.getRepositoryFullNamePrefix()));
        }

        if (criteria.getAuthorDateFrom() != null) {
            predicates.add(
                    FieldPredicate.greaterThanOrEqual(CommitField.AUTHOR_DATE.getCode(), criteria.getAuthorDateFrom()));
        }
        if (criteria.getAuthorDateTo() != null) {
            predicates
                    .add(FieldPredicate.lessThanOrEqual(CommitField.AUTHOR_DATE.getCode(), criteria.getAuthorDateTo()));
        }

        if (StringUtils.isNotBlank(criteria.getCommitSha())) {
            predicates.add(FieldPredicate.equals(CommitField.SHA.getCode(), criteria.getCommitSha()));
        }
        if (StringUtils.isNotBlank(criteria.getCommitShaStartsWith())) {
            predicates.add(FieldPredicate.startsWith(CommitField.SHA.getCode(), criteria.getCommitShaStartsWith()));
        }
        if (CollectionUtils.isNotEmpty(criteria.getCommitShas())) {
            predicates.add(FieldPredicate.in(CommitField.SHA.getCode(), new ArrayList<>(criteria.getCommitShas())));
        }
        if (StringUtils.isNotBlank(criteria.getMessageContains())) {
            predicates.add(FieldPredicate.contains(CommitField.MESSAGE.getCode(), criteria.getMessageContains()));
        }

        if (StringUtils.isNotBlank(criteria.getBranchName())) {
            predicates.add(FieldPredicate.equals(CommitField.BRANCH_NAME.getCode(), criteria.getBranchName()));
        }
        if (StringUtils.isNotBlank(criteria.getBranchNameContains())) {
            predicates
                    .add(FieldPredicate.contains(CommitField.BRANCH_NAME.getCode(), criteria.getBranchNameContains()));
        }
        if (StringUtils.isNotBlank(criteria.getBranchNamePrefix())) {
            predicates
                    .add(FieldPredicate.startsWith(CommitField.BRANCH_NAME.getCode(), criteria.getBranchNamePrefix()));
        }

        if (criteria.getIsMergeCommit() != null) {
            predicates.add(FieldPredicate.equals(CommitField.IS_MERGE_COMMIT.getCode(), criteria.getIsMergeCommit()));
        }
        if (criteria.getIsRevertCommit() != null) {
            predicates.add(FieldPredicate.equals(CommitField.IS_REVERT_COMMIT.getCode(), criteria.getIsRevertCommit()));
        }
        if (criteria.getIsReverted() != null) {
            predicates.add(FieldPredicate.equals(CommitField.IS_REVERTED.getCode(), criteria.getIsReverted()));
        }

        // --- be-macro-query: EXISTS / NOT EXISTS subquery (excluded commits) ---
        boolean hasAnalysisScope = criteria.getDevelopmentAnalysisId() != null
                || CollectionUtils.isNotEmpty(criteria.getDevelopmentAnalysisIds());
        if (hasAnalysisScope) {
            List<Predicate> subqueryWhere = subqueryWhereForExcluded(
                    criteria.getDevelopmentAnalysisId(),
                    criteria.getDevelopmentAnalysisIds());
            if (Boolean.TRUE.equals(criteria.getExcludeExcludedCommits())) {
                predicates.add(ExistsSubqueryPredicate.notExists(
                        ExcludedCommitJpaEntity.class,
                        List.of(CorrelationPair.of(CommitField.SHA.getCode(),
                                ExcludedCommitField.COMMIT_SHA.getCode())),
                        subqueryWhere));
            } else if (Boolean.TRUE.equals(criteria.getIncludeOnlyExcludedCommits())) {
                predicates.add(ExistsSubqueryPredicate.exists(
                        ExcludedCommitJpaEntity.class,
                        List.of(CorrelationPair.of(CommitField.SHA.getCode(),
                                ExcludedCommitField.COMMIT_SHA.getCode())),
                        subqueryWhere));
            }
        }

        // Base spec from be-macro-query (includes subquery predicate)
        Predicate rootPredicate = predicates.isEmpty()
                ? null
                : (predicates.size() == 1 ? predicates.getFirst() : LogicalPredicate.and(predicates));
        JpaSpecification<CommitJpaEntity> baseSpec = CONVERTER.toSpecification(rootPredicate);

        // --- Extension: JSONB author email (not yet in be-macro-query) ---
        JpaSpecification<CommitJpaEntity> authorSpec = authorEmailsSpec(criteria.getAuthorEmails());

        return authorSpec != null ? (JpaSpecification<CommitJpaEntity>) baseSpec.and(authorSpec) : baseSpec;
    }

    private static List<Predicate> subqueryWhereForExcluded(UUID singleAnalysisId, Set<UUID> analysisIds) {
        if (CollectionUtils.isNotEmpty(analysisIds)) {
            return List.of(FieldPredicate.in(ExcludedCommitField.ANALYSIS_ID.getCode(), new ArrayList<>(analysisIds)));
        }
        if (singleAnalysisId != null) {
            return List.of(FieldPredicate.equals(ExcludedCommitField.ANALYSIS_ID.getCode(), singleAnalysisId));
        }
        return List.of();
    }

    /**
     * Author emails IN – JSONB (author->>'email'); not supported by be-macro-query
     * path, so Jakarta extension.
     * Uses jsonb_object_field_text to match the expression index
     * idx_commit_author_email ((author->>'email')).
     */
    private static JpaSpecification<CommitJpaEntity> authorEmailsSpec(Set<String> authorEmails) {
        if (CollectionUtils.isEmpty(authorEmails)) {
            return null;
        }
        return (JpaSpecification<CommitJpaEntity>) (root, query, cb) -> {
            var emailPath = cb.function("jsonb_object_field_text", String.class,
                    root.get(CommitField.AUTHOR_JSON.getCode()), cb.literal("email"));
            return emailPath.in(authorEmails);
        };
    }
}
