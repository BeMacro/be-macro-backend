package com.bemacro.git.infrastructure.adapter.persistence.specification;

import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.query.specification.JpaSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("CommitSpecificationFactory")
class CommitSpecificationFactoryTest {

    private static final UUID ANALYSIS_ID = UUID.fromString("12345678-1234-1234-1234-123456789012");

    @Nested
    @DisplayName("toSpecification")
    class ToSpecification {

        @Test
        @DisplayName("returns non-null when criteria is null")
        void nullCriteria_returnsNonNull() {
            JpaSpecification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(null);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returns JpaSpecification when only developmentAnalysisId is set")
        void criteriaWithAnalysisId_returnsJpaSpecification() {
            CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .build();
            JpaSpecification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returns non-null when developmentAnalysisIds (set) is set")
        void criteriaWithAnalysisIds_returnsNonNull() {
            CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                    .developmentAnalysisIds(Set.of(ANALYSIS_ID))
                    .build();
            JpaSpecification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
        }

        @Test
        @DisplayName("returns non-null when multiple filter fields are set")
        void criteriaWithMultipleFields_returnsNonNull() {
            Instant now = Instant.now();
            CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .repositoryFullName("org/repo")
                    .authorDateFrom(now.minusSeconds(86400))
                    .authorDateTo(now)
                    .commitSha("abc123")
                    .branchName("main")
                    .build();
            JpaSpecification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returned spec is compatible with Spring Specification")
        void returnedSpecIsSpringSpecificationCompatible() {
            CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .build();
            JpaSpecification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(org.springframework.data.jpa.domain.Specification.class.isAssignableFrom(spec.getClass()));
        }
    }
}
