package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for PrBottleneck.
 * Represents bottlenecks aggregated from commits for a Pull Request.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "pr_bottlenecks", indexes = {
        @Index(name = "idx_pr_bottlenecks_pr", columnList = "pr_id"),
        @Index(name = "idx_pr_bottlenecks_type", columnList = "bottleneck_type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrBottleneckJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "pr_id", nullable = false)
    private UUID prId;

    @Column(name = "bottleneck_type", nullable = false, length = 50)
    private String bottleneckType;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "total_commits", nullable = false)
    private int totalCommits;

    @Column(name = "affected_commits", nullable = false)
    private int affectedCommits;

    @Column(name = "affected_percentage", nullable = false, columnDefinition = "double precision")
    private double affectedPercentage;

    @Column(name = "affected_commit_shas", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> affectedCommitShas;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
