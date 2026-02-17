package com.bemacro.git.application.port.output;

import com.bemacro.integration.core.presentation.model.PullRequestResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Port for fetching PRs from SCM providers.
 */
public interface PullRequestFetcher {

    List<PullRequestResponse> fetchPullRequests(FetchRequest request);

    String getProviderName();

    record FetchRequest(
            String repositoryUrl,
            String owner,
            String repo,
            String projectId,
            String organization,
            Instant lastSyncAt,
            Map<String, String> credentials) {
    }
}
