package com.bemacro.git.infrastructure.adapter.persistence.specification;

import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.query.specification.JpaSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PullRequestSpecificationFactory")
class PullRequestSpecificationFactoryTest {

    private static final UUID ANALYSIS_ID = UUID.fromString("12345678-1234-1234-1234-123456789012");

    @Nested
    @DisplayName("toSpecification")
    class ToSpecification {

        @Test
        @DisplayName("returns non-null when criteria is null")
        void nullCriteria_returnsNonNull() {
            JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(null);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returns non-null when developmentAnalysisId is null")
        void criteriaWithNullAnalysisId_returnsNonNull() {
            PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                    .developmentAnalysisId(null)
                    .build();
            JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
        }

        @Test
        @DisplayName("returns JpaSpecification when only developmentAnalysisId is set")
        void criteriaWithAnalysisId_returnsJpaSpecification() {
            PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .build();
            JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returns non-null when all optional fields are set")
        void criteriaWithAllFields_returnsNonNull() {
            Instant now = Instant.now();
            PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .targetRepoFullName("org/repo")
                    .targetRepoFullNamePrefix("org/")
                    .state("MERGED")
                    .createdAtFrom(now.minusSeconds(3600))
                    .createdAtTo(now)
                    .updatedAtAfter(now.minusSeconds(7200))
                    .build();
            JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(spec instanceof JpaSpecification);
        }

        @Test
        @DisplayName("returned spec is compatible with Spring Specification (JpaSpecification extends Specification)")
        void returnedSpecIsSpringSpecificationCompatible() {
            PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                    .developmentAnalysisId(ANALYSIS_ID)
                    .build();
            JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
            assertNotNull(spec);
            assertTrue(org.springframework.data.jpa.domain.Specification.class.isAssignableFrom(spec.getClass()));
        }
    }
}
