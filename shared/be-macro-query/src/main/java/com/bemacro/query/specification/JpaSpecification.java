package com.bemacro.query.specification;

import org.springframework.data.jpa.domain.Specification;

/**
 * JPA Specification type from be-macro-query.
 * Extends Spring's {@link Specification} so consumers can depend on be-macro-query
 * instead of spring-data-jpa for this type when using {@link SpecificationConverter}.
 */
public interface JpaSpecification<T> extends Specification<T> {
}
