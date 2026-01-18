package com.bemacro.integration.github.domain;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * Request for fetching pull requests.
 */
@Data
@Builder
public class FetchPullRequestsRequest {

    private String owner;
    private String repo;
    private String token;

    /**
     * Last sync timestamp for incremental sync.
     * If null, fetches all PRs.
     */
    private Instant lastSyncAt;

    /**
     * PR states to include: open, closed, all.
     */
    @Builder.Default
    private String state = "all";

    /**
     * Maximum number of PRs to fetch per page.
     */
    @Builder.Default
    private int perPage = 100;
}
