package com.bemacro.integration.core.presentation.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Request for fetching pull requests.
 */
@Data
@Builder
public class FetchPullRequestsRequest {

    private String repositoryUrl;
    private String owner;
    private String repo;
    private Instant lastSyncAt;

    @Builder.Default
    private String state = "all";
}
