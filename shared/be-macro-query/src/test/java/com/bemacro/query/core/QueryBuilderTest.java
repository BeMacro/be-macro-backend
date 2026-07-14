package com.bemacro.query.core;

import com.bemacro.exception.BusinessException;
import com.bemacro.query.predicate.ComparisonOperator;
import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalOperator;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class QueryBuilderTest {

    @Test
    @DisplayName("Calling 'and' before 'where' raises BusinessException instead of raw IllegalStateException")
    void andBeforeWhere_shouldRaiseBusinessException() {
        // Given
        QueryBuilder<String> builder = QueryBuilder.create();

        // When / Then
        assertThatThrownBy(() -> builder.and("field"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Calling 'or' before 'where' raises BusinessException instead of raw IllegalStateException")
    void orBeforeWhere_shouldRaiseBusinessException() {
        // Given
        QueryBuilder<String> builder = QueryBuilder.create();

        // When / Then
        assertThatThrownBy(() -> builder.or("field"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void testSimpleQuery() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").eq("value")
                .build();

        assertNotNull(query);
        assertFalse(query.isEmpty());
        assertNotNull(query.getPredicate());
        assertTrue(query.getPredicate() instanceof FieldPredicate);
    }

    @Test
    void testEmptyQuery() {
        Query<String> query = QueryBuilder.<String>create().build();

        assertNotNull(query);
        assertTrue(query.isEmpty());
        assertNull(query.getPredicate());
    }

    @Test
    void testMultipleAndConditions() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field1").eq("value1")
                .and("field2").eq("value2")
                .and("field3").eq("value3")
                .build();

        assertNotNull(query);
        assertFalse(query.isEmpty());
        Predicate predicate = query.getPredicate();
        // With multiple AND conditions, we get nested LogicalPredicates
        // The structure is: AND(AND(Field1, Field2), Field3)
        assertTrue(predicate instanceof LogicalPredicate);
        LogicalPredicate logicalPredicate = (LogicalPredicate) predicate;
        assertEquals(LogicalOperator.AND, logicalPredicate.getOperator());
        // Should have 2 predicates: one nested AND and one FieldPredicate
        assertEquals(2, logicalPredicate.getPredicates().size());
    }

    @Test
    void testOrCondition() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field1").eq("value1")
                .or("field2").eq("value2")
                .build();

        assertNotNull(query);
        Predicate predicate = query.getPredicate();
        assertTrue(predicate instanceof LogicalPredicate);
        LogicalPredicate logicalPredicate = (LogicalPredicate) predicate;
        assertEquals(LogicalOperator.OR, logicalPredicate.getOperator());
    }

    @Test
    void testComparisonOperators() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").greaterThan(10)
                .and("field2").lessThan(20)
                .and("field3").between(5, 15)
                .build();

        assertNotNull(query);
        assertFalse(query.isEmpty());
    }

    @Test
    void testInOperator() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").in("value1", "value2", "value3")
                .build();

        assertNotNull(query);
        Predicate predicate = query.getPredicate();
        assertTrue(predicate instanceof FieldPredicate);
        FieldPredicate fieldPredicate = (FieldPredicate) predicate;
        assertEquals(ComparisonOperator.IN, fieldPredicate.getOperator());
        assertEquals(3, fieldPredicate.getValues().size());
    }

    @Test
    void testStringOperators() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").contains("test")
                .and("field2").startsWith("prefix")
                .and("field3").endsWith("suffix")
                .build();

        assertNotNull(query);
        assertFalse(query.isEmpty());
    }

    @Test
    void testNullChecks() {
        Query<String> query = QueryBuilder.<String>create()
                .where("field").isNull()
                .and("field2").isNotNull()
                .build();

        assertNotNull(query);
        assertFalse(query.isEmpty());
    }

    @Test
    void testNestedQuery() {
        Query<String> nestedQuery = QueryBuilder.<String>create()
                .where("nestedField").eq("nestedValue")
                .build();

        Query<String> mainQuery = QueryBuilder.<String>create()
                .where("field").eq("value")
                .and(nestedQuery)
                .build();

        assertNotNull(mainQuery);
        assertFalse(mainQuery.isEmpty());
    }
}
