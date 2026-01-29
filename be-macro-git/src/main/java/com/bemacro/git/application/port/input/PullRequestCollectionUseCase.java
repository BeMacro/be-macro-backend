package com.bemacro.git.application.port.input;

import com.bemacro.git.domain.entity.PullRequest;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Use case for collecting Pull Requests from SCM providers.
 */
public interface PullRequestCollectionUseCase {

    CollectResult collectPullRequests(CollectCommand command);

    CollectResult reanalyze(UUID datasourceId);

    @Data
    @Builder
    class CollectCommand {
        private UUID datasourceId;
        /** Development analysis ID for storing PRs (scope). */
        private UUID developmentAnalysisId;
        private String provider;
        private String repositoryUrl;
        private String owner;
        private String repo;
        private String projectId;
        private String organization;
        private String credentialsKey;
    }

    @Data
    @Builder
    class CollectResult {
        private boolean success;
        private int newPullRequests;
        private int updatedPullRequests;
        private int totalPullRequests;
        private Instant syncedAt;
        private String errorMessage;
        private List<PullRequest> pullRequests;
    }
}
