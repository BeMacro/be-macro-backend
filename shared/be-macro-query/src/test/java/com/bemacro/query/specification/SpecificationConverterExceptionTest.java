package com.bemacro.query.specification;

import com.bemacro.exception.BusinessException;
import com.bemacro.query.predicate.ComparisonOperator;
import com.bemacro.query.predicate.FieldPredicate;
import com.bemacro.query.predicate.LogicalOperator;
import com.bemacro.query.predicate.LogicalPredicate;
import com.bemacro.query.predicate.Predicate;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Verifies that malformed predicates raise {@link BusinessException} (via the
 * BeMacroException hierarchy) instead of raw {@code IllegalArgumentException} /
 * {@code IllegalStateException}, so {@code BaseControllerAdvice} can map them to
 * a proper HTTP error response (P0-4).
 */
@ExtendWith(MockitoExtension.class)
class SpecificationConverterExceptionTest {

    private final SpecificationConverter converter = new SpecificationConverter();

    @Mock
    private Root<Object> root;
    @Mock
    private CriteriaQuery<?> query;
    @Mock
    private CriteriaBuilder criteriaBuilder;
    @Mock
    private Path<Object> path;

    @Nested
    @DisplayName("Field predicate validation")
    class FieldPredicateValidation {

        @Test
        @DisplayName("A field predicate with neither operator nor stringOperator raises BusinessException")
        void missingOperator_shouldRaiseBusinessException() {
            // Given
            lenient().when(root.get(anyString())).thenReturn(path);
            FieldPredicate predicate = FieldPredicate.builder()
                    .fieldName("someField")
                    .build();
            JpaSpecification<Object> spec = converter.toSpecification(predicate);

            // When / Then
            assertThatThrownBy(() -> spec.toPredicate(root, query, criteriaBuilder))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        @DisplayName("A BETWEEN predicate with the wrong number of values raises BusinessException")
        void betweenWithWrongValueCount_shouldRaiseBusinessException() {
            // Given
            when(root.get(anyString())).thenReturn(path);
            FieldPredicate predicate = FieldPredicate.builder()
                    .fieldName("someField")
                    .operator(ComparisonOperator.BETWEEN)
                    .values(List.of(1))
                    .build();
            JpaSpecification<Object> spec = converter.toSpecification(predicate);

            // When / Then
            assertThatThrownBy(() -> spec.toPredicate(root, query, criteriaBuilder))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Nested
    @DisplayName("Logical predicate validation")
    class LogicalPredicateValidation {

        @Test
        @DisplayName("A NOT predicate with more than one nested predicate raises BusinessException")
        void notWithMultiplePredicates_shouldRaiseBusinessException() {
            // Given
            Predicate first = FieldPredicate.equals("a", 1);
            Predicate second = FieldPredicate.equals("b", 2);
            LogicalPredicate notPredicate = LogicalPredicate.builder()
                    .operator(LogicalOperator.NOT)
                    .predicates(List.of(first, second))
                    .build();
            JpaSpecification<Object> spec = converter.toSpecification(notPredicate);

            // When / Then
            assertThatThrownBy(() -> spec.toPredicate(root, query, criteriaBuilder))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
