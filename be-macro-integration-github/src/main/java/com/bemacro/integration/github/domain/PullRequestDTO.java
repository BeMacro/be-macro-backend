package com.bemacro.integration.github.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pull Request data transfer object.
 * Contains all PR metadata fetched from GitHub API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestDTO {

    private Long externalId;
    private Integer number;
    private String title;
    private String body;

    // Author
    private String authorLogin;
    private String authorEmail;

    // Branches
    private String sourceBranch;
    private String targetBranch;
    private String sourceRepoFullName;
    private String targetRepoFullName;

    // State
    private PRState state;
    private boolean draft;
    private boolean revert;
    private String revertedPRNumber;

    // Timestamps
    private Instant createdAt;
    private Instant updatedAt;
    private Instant mergedAt;
    private Instant closedAt;

    // Stats
    private Integer additions;
    private Integer deletions;
    private Integer changedFilesCount;

    // Merge info
    private String mergedBy;
    private String mergeCommitSha;

    // Commit references - NOT fetching, just linking
    @Builder.Default
    private Set<String> commitShas = new HashSet<>();

    // Reviews
    @Builder.Default
    private List<PRReviewDTO> reviews = new ArrayList<>();

    // Web URL
    private String webUrl;

    // Raw JSON for extensibility
    private String rawJson;

    /**
     * Detect if this PR is a revert based on title.
     */
    public boolean detectRevert() {
        if (title == null)
            return false;
        String lowerTitle = title.toLowerCase();
        return lowerTitle.startsWith("revert ")
                || lowerTitle.matches("^revert\\s*[\"'].*");
    }
}
