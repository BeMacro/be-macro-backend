package com.bemacro.git.domain.entity;

import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.core.model.ReviewState;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.metrics.ComputedPrMetrics;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Pull Request domain entity.
 * Stats (additions, deletions) are calculated from linked commits at runtime.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequest {

    private UUID id;
    private UUID developmentAnalysisId;
    private String externalId;
    private Integer number;
    private String title;
    private String description;
    private Contributor author;
    private String sourceBranch;
    private String targetBranch;
    private String sourceRepoFullName;
    private String targetRepoFullName;
    private PullRequestState state;
    private boolean draft;
    private boolean revert;
    private String revertedRef;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant mergedAt;
    private Instant closedAt;
    private String mergedBy;
    private String mergeCommitSha;
    private String webUrl;
    private String provider;

    @Builder.Default
    private List<PullRequestReview> reviews = new ArrayList<>();

    @Builder.Default
    private Set<String> commitShas = new HashSet<>();

    /**
     * Pre-computed metrics for fast retrieval.
     * Calculated after sync and cached.
     * Contains cycle time breakdown, size category, review rounds, etc.
     */
    private ComputedPrMetrics computedMetrics;

    // ============ PR BOTTLENECK & FLAG FIELDS ============

    /**
     * Whether this PR has merge conflicts.
     * Detected during PR sync from Git API.
     */
    private Boolean hasMergeConflicts;

    /**
     * Mergeable state from Git API (clean, dirty, unstable, unknown).
     */
    private String mergeableState;

    /**
     * When merge conflicts were last checked.
     */
    private Instant conflictsCheckedAt;

    /**
     * Whether this PR is a quick fix based on title pattern matching.
     */
    private Boolean isQuickFix;

    /**
     * The quick fix pattern that matched (if any).
     */
    private String quickFixPatternMatched;

    /**
     * Number of hotspot files in this PR.
     * Hotspot files are files with high churn rate.
     */
    private Integer hotspotFileCount;

    /**
     * List of hotspot file paths.
     * Stored as JSON in database.
     */
    private List<String> hotspotFiles;

    /**
     * List of bottleneck types detected for this PR.
     * Examples: HIGH_CHURN, LARGE_COMMITS, WORK_TYPE_IMBALANCE, MIXED_BOTTLENECKS
     * Stored as JSON in database.
     */
    private List<String> bottlenecks;

    public Long timeToMergeHours() {
        if (mergedAt == null || createdAt == null)
            return null;
        return java.time.Duration.between(createdAt, mergedAt).toHours();
    }

    public Long timeToFirstReviewHours() {
        if (reviews.isEmpty() || createdAt == null)
            return null;

        Instant firstReview = reviews.stream()
                .map(PullRequestReview::getSubmittedAt)
                .filter(java.util.Objects::nonNull)
                .min(Instant::compareTo)
                .orElse(null);

        if (firstReview == null)
            return null;
        return java.time.Duration.between(createdAt, firstReview).toHours();
    }

    public int approvalCount() {
        return (int) reviews.stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .count();
    }

    public int reviewerCount() {
        return (int) reviews.stream()
                .map(r -> r.getReviewer().email())
                .distinct()
                .count();
    }

    /**
     * Counts review rounds (changes_requested → new commits → re-review cycles).
     */
    public int countReviewRounds() {
        if (reviews.isEmpty()) {
            return 0;
        }

        int rounds = 1; // At least one round if there are reviews
        long changesRequestedCount = reviews.stream()
                .filter(r -> r.getState() == ReviewState.CHANGES_REQUESTED)
                .count();

        // Each CHANGES_REQUESTED typically leads to another round
        rounds += (int) changesRequestedCount;

        return rounds;
    }

    /**
     * Checks if PR was approved on first pass (no CHANGES_REQUESTED).
     */
    public boolean isFirstPassApproval() {
        return reviews.stream()
                .noneMatch(r -> r.getState() == ReviewState.CHANGES_REQUESTED);
    }

    /**
     * Counts total comments from all reviews.
     */
    public int totalComments() {
        return reviews.stream()
                .mapToInt(r -> r.getBody() != null && !r.getBody().isBlank() ? 1 : 0)
                .sum();
    }

    /**
     * Checks if computed metrics are available.
     */
    public boolean hasComputedMetrics() {
        return computedMetrics != null && computedMetrics.calculatedAt() != null;
    }
}
