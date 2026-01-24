package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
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
 * Domain entity representing a Git commit with raw data.
 * Contains all commit metadata and file changes with line-level blame.
 * 
 * No pre-computed aggregates (additions, deletions, etc.) - all metrics
 * are calculated at runtime from raw line data.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Commit {

    /**
     * Commit SHA - natural primary key.
     */
    private CommitSha id;

    /**
     * Datasource ID this commit belongs to.
     */
    private UUID datasourceId;

    /**
     * Analysis ID this commit belongs to.
     */
    private UUID developmentAnalysisId;

    /**
     * Full repository name (e.g., "owner/repo").
     */
    private String repositoryFullName;

    /**
     * Full commit message.
     */
    private String message;

    /**
     * Commit author.
     */
    private Contributor author;

    /**
     * Commit committer (may differ from author).
     */
    private Contributor committer;

    /**
     * Author date (when the commit was originally authored).
     */
    private Instant authorDate;

    /**
     * Committer date (when the commit was committed).
     */
    private Instant committerDate;

    /**
     * Parent commit SHAs.
     */
    @Builder.Default
    private Set<String> parentShas = new HashSet<>();

    /**
     * Whether this is a merge commit (more than one parent).
     */
    private boolean isMergeCommit;

    /**
     * Whether this commit reverts another commit.
     */
    private boolean isRevertCommit;

    /**
     * SHA of the commit that this commit reverts (if isRevertCommit is true).
     */
    private String revertedCommitSha;

    /**
     * Whether this commit has been reverted by another commit.
     */
    private boolean isReverted;

    /**
     * SHA of the commit that reverted this commit (if isReverted is true).
     */
    private String revertedByCommitSha;

    /**
     * Branch name where this commit was made.
     */
    private String branchName;

    /**
     * Web URL to view this commit.
     */
    private String webUrl;

    /**
     * SCM platform (GitHub, GitLab, etc.).
     */
    private SCMPlatform platform;

    /**
     * File changes with line-level blame data.
     */
    @Builder.Default
    private List<FileChange> fileChanges = new ArrayList<>();

    /**
     * Raw JSON response from the platform API.
     * Stored for future extensibility.
     */
    private String rawJson;

    /**
     * Pre-computed metrics for fast retrieval.
     * Calculated after sync and cached.
     * Contains work type breakdown, contribution score, etc.
     */
    private ComputedCommitMetrics computedMetrics;

    // ============ RUNTIME CALCULATIONS ============
    // These methods calculate from raw data when needed

    /**
     * Returns the short SHA (first 7 characters).
     */
    public String shortSha() {
        return id != null ? id.shortSha() : null;
    }

    /**
     * Counts total new lines across all files.
     */
    public int totalNewLines() {
        return fileChanges.stream()
                .mapToInt(FileChange::countNewLines)
                .sum();
    }

    /**
     * Counts total deleted lines across all files.
     */
    public int totalDeletedLines() {
        return fileChanges.stream()
                .mapToInt(FileChange::countDeletedLines)
                .sum();
    }

    /**
     * Counts total modified lines across all files.
     */
    public int totalModifiedLines() {
        return fileChanges.stream()
                .mapToInt(FileChange::countModifiedLines)
                .sum();
    }

    /**
     * Returns total file count.
     */
    public int fileCount() {
        return fileChanges.size();
    }

    /**
     * Checks if computed metrics need recalculation.
     */
    public boolean needsMetricRecalculation(String currentConfigHash) {
        return computedMetrics == null || computedMetrics.needsRecalculation(currentConfigHash);
    }

    /**
     * Checks if computed metrics are available.
     */
    public boolean hasComputedMetrics() {
        return computedMetrics != null && computedMetrics.calculatedAt() != null;
    }
}
