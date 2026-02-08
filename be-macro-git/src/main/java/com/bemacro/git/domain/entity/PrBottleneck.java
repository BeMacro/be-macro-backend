package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain entity representing a PR bottleneck aggregated from commits.
 * Contains bottleneck type, severity, and affected commit information.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrBottleneck {

    private UUID id;

    /**
     * Pull Request ID this bottleneck belongs to.
     */
    private UUID prId;

    /**
     * Bottleneck type (e.g., HIGH_CHURN, LARGE_COMMITS, WORK_TYPE_IMBALANCE, MIXED_BOTTLENECKS).
     */
    private String bottleneckType;

    /**
     * Severity level (INFO, WARNING, CRITICAL).
     */
    private String severity;

    /**
     * Total number of commits in the PR.
     */
    private int totalCommits;

    /**
     * Number of commits affected by this bottleneck.
     */
    private int affectedCommits;

    /**
     * Percentage of affected commits (0-100).
     */
    private double affectedPercentage;

    /**
     * SHA hashes of affected commits (max 100 for drill-down).
     * Stored as JSON in database.
     */
    private List<String> affectedCommitShas;

    /**
     * When this bottleneck was first detected.
     */
    private Instant createdAt;

    /**
     * When this bottleneck was last updated.
     */
    private Instant updatedAt;
}
