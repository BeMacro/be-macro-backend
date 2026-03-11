package com.bemacro.integration.scm.azure;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;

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
