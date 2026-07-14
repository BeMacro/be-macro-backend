package com.bemacro.git.infrastructure.adapter.scm.azure;

import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;

public final class AzurePolicies {

    private AzurePolicies() {
    }

    public static FetchPolicy<PullRequestResponse> pullRequests(String organization, String project,
                                                                 String repositoryId) {
        return new FetchPolicy<>(
                ctx -> AzureDevOpsEndpoint.PULL_REQUESTS.toUrl(null, organization, project, repositoryId)
                        + "?api-version=7.1&$top=100&searchCriteria.status=all",
                PaginationType.OFFSET,
                100,
                "value",
                ctx -> HeaderFactories.basicAuth(ctx.token()),
                (node, ctx) -> AzureMappers.toPullRequest(node, ctx),
                null,
                null
        );
    }
}