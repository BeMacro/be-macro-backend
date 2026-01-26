package com.bemacro.git.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing an excluded commit for a specific analysis.
 * 
 * Excluded commits are not included in metric calculations.
 * Users can exclude commits that are noise (e.g., auto-generated, merge commits)
 * and later re-include them if needed.
 */
@Entity
@Table(name = "excluded_commits", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"analysis_id", "commit_sha"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExcludedCommit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Reference to the analysis this exclusion belongs to.
     */
    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    /**
     * The SHA of the excluded commit.
     */
    @Column(name = "commit_sha", nullable = false, length = 40)
    private String commitSha;

    /**
     * When the commit was excluded.
     */
    @Column(name = "excluded_at", nullable = false)
    @Builder.Default
    private Instant excludedAt = Instant.now();

    /**
     * Who excluded the commit (email or username).
     */
    @Column(name = "excluded_by")
    private String excludedBy;

    /**
     * Optional reason for exclusion.
     */
    @Column(name = "reason")
    private String reason;
}
