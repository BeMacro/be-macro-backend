package com.bemacro.git.infrastructure.adapter.persistence.specification;

import com.bemacro.git.domain.constant.CommitField;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

/**
 * Reusable JPA Specifications for Commit queries.
 * Single place for all commit filter logic; repository stays thin (findAll/count/findOne with spec only).
 */
public final class CommitSpecifications {

    private CommitSpecifications() {
    }

    public static Specification<CommitJpaEntity> bySha(String sha) {
        return (root, query, cb) -> sha == null ? cb.conjunction() : cb.equal(root.get(CommitField.SHA.getCode()), sha);
    }

    public static Specification<CommitJpaEntity> byDevelopmentAnalysisId(UUID developmentAnalysisId) {
        return (root, query, cb) -> developmentAnalysisId == null
                ? cb.conjunction()
                : cb.equal(root.get(CommitField.DEVELOPMENT_ANALYSIS_ID.getCode()), developmentAnalysisId);
    }

    public static Specification<CommitJpaEntity> byDevelopmentAnalysisIdAndRepositoryFullName(
            UUID developmentAnalysisId, String repositoryFullName) {
        return Specification.<CommitJpaEntity>where(byDevelopmentAnalysisId(developmentAnalysisId))
                .and((root, query, cb) -> repositoryFullName == null || repositoryFullName.isBlank()
                        ? cb.conjunction()
                        : cb.equal(root.get(CommitField.REPOSITORY_FULL_NAME.getCode()), repositoryFullName));
    }

    public static Specification<CommitJpaEntity> byRepositoryFullName(String repositoryFullName) {
        return (root, query, cb) -> repositoryFullName == null || repositoryFullName.isBlank()
                ? cb.conjunction()
                : cb.equal(root.get(CommitField.REPOSITORY_FULL_NAME.getCode()), repositoryFullName);
    }
}
