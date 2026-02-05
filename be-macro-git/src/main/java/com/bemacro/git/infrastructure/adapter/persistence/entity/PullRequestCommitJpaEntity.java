package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for PullRequestCommit junction table.
 * Represents the many-to-many relationship between PullRequests and Commits.
 *
 * IMPORTANT: This relationship is created once during PR sync and never recalculated.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "pull_request_commits", indexes = {
        @Index(name = "idx_pr_commits_pr", columnList = "pr_id"),
        @Index(name = "idx_pr_commits_commit", columnList = "commit_sha"),
        @UniqueConstraint(name = "uk_pr_commit", columnNames = {"pr_id", "commit_sha"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestCommitJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "pr_id", nullable = false)
    private UUID prId;

    @Column(name = "commit_sha", nullable = false, length = 40)
    private String commitSha;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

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
