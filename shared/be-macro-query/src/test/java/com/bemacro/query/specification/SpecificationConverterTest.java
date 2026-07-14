package com.bemacro.query.specification;

import com.bemacro.query.core.Query;
import com.bemacro.query.core.QueryBuilder;
import com.bemacro.query.predicate.FieldPredicate;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.*;

class SpecificationConverterTest {

    @Test
    void testConvertSimpleQuery() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").eq("value")
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertEmptyQuery() {
        Query<String> query = QueryBuilder.<String>create().build();
        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertComplexQuery() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field1").eq("value1")
                .and("field2").greaterThan(10)
                .and("field3").contains("test")
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertWithOr() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field1").eq("value1")
                .or("field2").eq("value2")
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertWithIn() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").in("value1", "value2", "value3")
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertWithBetween() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").between(10, 20)
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }

    @Test
    void testConvertWithNullChecks() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").isNull()
                .and("field2").isNotNull()
                .build();

        Specification<String> spec = query.toSpecification();
        assertNotNull(spec);
    }
}
