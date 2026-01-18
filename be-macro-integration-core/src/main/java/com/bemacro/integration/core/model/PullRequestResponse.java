package com.bemacro.integration.core.model;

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
 * Unified Pull Request response for all SCM providers.
 * Stats are calculated from commit blame data, not stored here.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestResponse {

    private String externalId;
    private Integer number;
    private String title;
    private String description;
    private String authorUsername;
    private String authorEmail;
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
    private List<ReviewResponse> reviews = new ArrayList<>();

    @Builder.Default
    private Set<String> commitShas = new HashSet<>();
}
