package com.bemacro.specification.infrastructure.adapter.persistence.specification;

import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;
import com.bemacro.query.specification.JpaSpecification;
import com.bemacro.query.specification.SpecificationConverter;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.domain.query.SpecificationItemFilterCriteria;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Builds JPA Specification from {@link SpecificationItemFilterCriteria}.
 * Uses be-macro-query (Predicate + SpecificationConverter).
 */
public final class SpecificationItemSpecificationFactory {

    private static final SpecificationConverter CONVERTER = new SpecificationConverter();

    private SpecificationItemSpecificationFactory() {
    }

    public static JpaSpecification<SpecificationItem> toSpecification(SpecificationItemFilterCriteria criteria) {
        if (criteria == null) {
            return CONVERTER.toSpecification(null);
        }

        List<Predicate> predicates = new ArrayList<>();

        if (criteria.getAnalysisId() != null) {
            predicates.add(FieldPredicate.equals("analysisId", criteria.getAnalysisId()));
        }

        if (criteria.getPhases() != null && !criteria.getPhases().isEmpty()) {
            predicates.add(FieldPredicate.in("phase", new ArrayList<>(criteria.getPhases())));
        }

        if (criteria.getTypes() != null && !criteria.getTypes().isEmpty()) {
            predicates.add(FieldPredicate.in("type", new ArrayList<>(criteria.getTypes())));
        }

        if (criteria.getStates() != null && !criteria.getStates().isEmpty()) {
            predicates.add(FieldPredicate.in("state", new ArrayList<>(criteria.getStates())));
        }

        if (Boolean.TRUE.equals(criteria.getDefectOnly())) {
            predicates.add(FieldPredicate.equals("isDefect", true));
        }

        Predicate rootPredicate = predicates.isEmpty()
                ? null
                : predicates.size() == 1
                ? predicates.get(0)
                : LogicalPredicate.and(predicates);

        return CONVERTER.toSpecification(rootPredicate);
    }
}
