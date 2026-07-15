package com.bemacro.organization.infrastructure.adapter.persistence.specification;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamScoreCardJpaEntity;
import com.bemacro.query.specification.JpaSpecification;

import org.apache.commons.lang3.StringUtils;

import java.util.UUID;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * Builds JPA Specification for TeamScoreCard JSONB queries.
 * Uses jakarta CriteriaBuilder directly for JSONB @> operator (not supported by be-macro-query).
 */
public final class TeamScoreCardSpecificationFactory {

    private TeamScoreCardSpecificationFactory() {
    }

    /**
     * Finds team IDs that have a specific analysis linked in their scorecard selections.
     * Uses JSONB @> operator to check if selections contains the analysis type and ID.
     * Example: selections @> jsonb_build_object('GIT', ['analysis-id'])
     */
    public static JpaSpecification<TeamScoreCardJpaEntity> hasAnalysisSelection(String analysisType, UUID analysisId) {
        if (StringUtils.isBlank(analysisType) || analysisId == null) {
            return null;
        }

        return (root, query, cb) -> {
            // selections @> jsonb_build_object('GIT', jsonb_build_array('analysis-id'))
            var jsonBuilder = cb.function("jsonb_build_object", String.class,
                    cb.literal(analysisType),
                    cb.function("jsonb_build_array", String.class,
                            cb.literal(analysisId.toString())));

            return cb.isTrue(cb.function("@>", Boolean.class,
                    root.get("selections"),
                    jsonBuilder));
        };
    }
}