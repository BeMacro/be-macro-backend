package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.persistence.converter.ContributorJsonConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * JPA entity for commits.
 * Maps to the 'commits' table with JSONB support for nested objects.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "commits", indexes = {
        @Index(name = "idx_commit_analysis", columnList = "development_analysis_id"),
        @Index(name = "idx_commit_author_date", columnList = "author_date"),
        @Index(name = "idx_commit_branch", columnList = "branch_name")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommitJpaEntity {

    /**
     * SHA is the natural primary key.
     */
    @Id
    @Column(name = "sha", length = 40, nullable = false)
    private String sha;

    @Column(name = "development_analysis_id", nullable = false)
    private UUID developmentAnalysisId;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "repository_full_name", length = 255)
    private String repositoryFullName;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    /**
     * Author stored as JSONB.
     */
    @Column(name = "author", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ContributorJsonConverter.class)
    private ContributorJson author;

    /**
     * Committer stored as JSONB.
     */
    @Column(name = "committer", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ContributorJsonConverter.class)
    private ContributorJson committer;

    @Column(name = "author_date", nullable = false)
    private Instant authorDate;

    @Column(name = "committer_date")
    private Instant committerDate;

    /**
     * Parent SHAs stored as PostgreSQL text array.
     */
    @Column(name = "parent_shas", columnDefinition = "text[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private String[] parentShas;

    @Column(name = "is_merge_commit")
    private boolean isMergeCommit;

    @Column(name = "is_revert_commit")
    private boolean isRevertCommit;

    @Column(name = "reverted_commit_sha", length = 40)
    private String revertedCommitSha;

    @Column(name = "is_reverted")
    private boolean isReverted;

    @Column(name = "reverted_by_commit_sha", length = 40)
    private String revertedByCommitSha;

    @Column(name = "branch_name", length = 255)
    private String branchName;

    @Column(name = "web_url", length = 512)
    private String webUrl;

    @Column(name = "platform", length = 20)
    @Enumerated(EnumType.STRING)
    private SCMPlatform platform;

    /**
     * Raw JSON response for future extensibility.
     */
    @Column(name = "raw_json", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String rawJson;

    // BaseEntity not extended: primary key is String 'sha' (natural PK), not UUID 'id'
@Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    // ==================== COMPUTED METRICS ====================

    /**
     * Work type breakdown: NEW_WORK lines (new code added).
     */
    @Column(name = "work_type_new_work_lines")
    @Builder.Default
    private Integer workTypeNewWorkLines = 0;

    /**
     * Work type breakdown: REFACTOR lines (modifying code older than churn threshold).
     */
    @Column(name = "work_type_refactor_lines")
    @Builder.Default
    private Integer workTypeRefactorLines = 0;

    /**
     * Work type breakdown: CHURN lines (self-rework within threshold).
     */
    @Column(name = "work_type_churn_lines")
    @Builder.Default
    private Integer workTypeChurnLines = 0;

    /**
     * Work type breakdown: HELP_OTHERS lines (fixing others' recent code).
     */
    @Column(name = "work_type_help_others_lines")
    @Builder.Default
    private Integer workTypeHelpOthersLines = 0;

    /**
     * Work type breakdown: DELETED lines.
     */
    @Column(name = "work_type_deleted_lines")
    @Builder.Default
    private Integer workTypeDeletedLines = 0;

    /**
     * Contribution score (impact metric: new + refactor + helpOthers).
     */
    @Column(name = "contribution_score")
    @Builder.Default
    private Double contributionScore = 0.0;

    /**
     * Computed total additions (for quick queries).
     */
    @Column(name = "computed_total_additions")
    @Builder.Default
    private Integer computedTotalAdditions = 0;

    /**
     * Computed total deletions (for quick queries).
     */
    @Column(name = "computed_total_deletions")
    @Builder.Default
    private Integer computedTotalDeletions = 0;

    /**
     * Computed files changed count (for quick queries).
     */
    @Column(name = "computed_files_changed")
    @Builder.Default
    private Integer computedFilesChanged = 0;

    /**
     * Config hash when metrics were calculated.
     * Used to detect when settings change and metrics need recalculation.
     */
    @Column(name = "config_hash", length = 64)
    private String configHash;

    /**
     * Timestamp when metrics were last calculated.
     */
    @Column(name = "metrics_calculated_at")
    private Instant metricsCalculatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Embedded JSON structure for Contributor.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContributorJson {
        private String name;
        private String email;
    }
}
