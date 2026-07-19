package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.infrastructure.adapter.persistence.converter.ContributorJsonConverter;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "pull_requests", indexes = {
        @Index(name = "idx_pr_analysis", columnList = "development_analysis_id"),
        @Index(name = "idx_pr_state", columnList = "state"),
        @Index(name = "idx_pr_updated_at", columnList = "updated_at"),
        @Index(name = "idx_pr_created_at", columnList = "created_at"),
        @Index(name = "idx_pr_quick_fix", columnList = "is_quick_fix"),
        @Index(name = "idx_pr_conflicts", columnList = "has_merge_conflicts")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "development_analysis_id", nullable = false)
    private UUID developmentAnalysisId;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Column(name = "number")
    private Integer number;

    @Column(name = "title", length = 500)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "author", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ContributorJsonConverter.class)
    private ContributorJson author;

    @Column(name = "source_branch")
    private String sourceBranch;

    @Column(name = "target_branch")
    private String targetBranch;

    @Column(name = "source_repo_full_name")
    private String sourceRepoFullName;

    @Column(name = "target_repo_full_name")
    private String targetRepoFullName;

    @Column(name = "state", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private PullRequestState state;

    @Column(name = "draft")
    private boolean isDraft;

    @Column(name = "revert")
    private boolean isRevert;

    @Column(name = "reverted_ref")
    private String revertedRef;

    // BaseEntity not extended: manual UUID generation in @PrePersist conflicts with BaseEntity's @GeneratedValue
@Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "merged_at")
    private Instant mergedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "merged_by")
    private String mergedBy;

    @Column(name = "merge_commit_sha", length = 40)
    private String mergeCommitSha;

    @Column(name = "web_url", length = 512)
    private String webUrl;

    @Column(name = "provider", length = 50)
    private String provider;

    @Builder.Default
    @Column(name = "commit_shas", columnDefinition = "text[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private Set<String> commitShas = new HashSet<>();

    // ============ PR BOTTLENECK & FLAG FIELDS ============

    /**
     * Whether this PR has merge conflicts.
     * Detected during PR sync from Git API.
     */
    @Column(name = "has_merge_conflicts")
    private Boolean hasMergeConflicts;

    /**
     * When merge conflicts were last checked.
     */
    @Column(name = "conflicts_checked_at")
    private Instant conflictsCheckedAt;

    /**
     * Whether this PR is a quick fix based on title pattern matching.
     */
    @Column(name = "is_quick_fix")
    private Boolean isQuickFix;

    /**
     * The quick fix pattern that matched (if any).
     */
    @Column(name = "quick_fix_pattern_matched", length = 255)
    private String quickFixPatternMatched;

    /**
     * List of bottleneck types detected for this PR.
     * Examples: HIGH_CHURN, LARGE_COMMITS, WORK_TYPE_IMBALANCE, MIXED_BOTTLENECKS
     * Stored as JSONB in database.
     */
    @Column(name = "bottlenecks", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> bottlenecks;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
