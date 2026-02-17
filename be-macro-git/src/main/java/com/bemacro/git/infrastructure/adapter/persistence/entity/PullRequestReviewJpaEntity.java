package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.infrastructure.adapter.persistence.converter.ContributorJsonConverter;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.integration.core.presentation.model.ReviewState;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pull_request_reviews", indexes = {
        @Index(name = "idx_review_pr", columnList = "pull_request_id"),
        @Index(name = "idx_review_state", columnList = "state")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestReviewJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "pull_request_id", nullable = false)
    private UUID pullRequestId;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(name = "reviewer", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ContributorJsonConverter.class)
    private ContributorJson reviewer;

    @Column(name = "state", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private ReviewState state;

    @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
