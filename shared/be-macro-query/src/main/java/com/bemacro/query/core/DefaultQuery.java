package com.bemacro.query.core;

import com.bemacro.query.predicate.Predicate;
import com.bemacro.query.specification.SpecificationConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

/**
 * Default implementation of Query interface.
 */
@RequiredArgsConstructor
public class DefaultQuery<T> implements Query<T> {

    private final Predicate predicate;
    private final SpecificationConverter converter = new SpecificationConverter();

    @Override
    public Predicate getPredicate() {
        return predicate;
    }

    @Override
    public Specification<T> toSpecification() {
        if (predicate == null) {
            return Specification.unrestricted();
        }
        return converter.toSpecification(predicate);
    }

    @Override
    public boolean isEmpty() {
        return predicate == null;
    }
}
