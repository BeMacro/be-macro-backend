package com.bemacro.common.filter;

import org.springframework.data.jpa.domain.Specification;

import java.util.function.Supplier;

/**
 * Builder for composing JPA Specifications with null-safety.
 * Allows fluent chaining of specifications.
 *
 * @param <T> Entity type
 */
public class SpecificationBuilder<T> {

    private Specification<T> spec;

    public SpecificationBuilder() {
        this.spec = Specification.unrestricted();
    }

    /**
     * Add a specification with AND
     */
    public SpecificationBuilder<T> and(Specification<T> other) {
        if (other != null) {
            spec = spec.and(other);
        }
        return this;
    }

    /**
     * Add a specification with AND only if condition is true
     */
    public SpecificationBuilder<T> andIf(boolean condition, Supplier<Specification<T>> supplier) {
        if (condition && supplier != null) {
            Specification<T> other = supplier.get();
            if (other != null) {
                spec = spec.and(other);
            }
        }
        return this;
    }

    /**
     * Add a specification with OR
     */
    public SpecificationBuilder<T> or(Specification<T> other) {
        if (other != null) {
            spec = spec.or(other);
        }
        return this;
    }

    /**
     * Add a specification with OR only if condition is true
     */
    public SpecificationBuilder<T> orIf(boolean condition, Supplier<Specification<T>> supplier) {
        if (condition && supplier != null) {
            Specification<T> other = supplier.get();
            if (other != null) {
                spec = spec.or(other);
            }
        }
        return this;
    }

    /**
     * Build the final specification
     */
    public Specification<T> build() {
        return spec;
    }

    /**
     * Static factory method
     */
    public static <T> SpecificationBuilder<T> of() {
        return new SpecificationBuilder<>();
    }

    /**
     * Static factory method with initial specification
     */
    public static <T> SpecificationBuilder<T> of(Specification<T> initial) {
        SpecificationBuilder<T> builder = new SpecificationBuilder<>();
        builder.spec = initial != null ? initial : Specification.unrestricted();
        return builder;
    }
}
