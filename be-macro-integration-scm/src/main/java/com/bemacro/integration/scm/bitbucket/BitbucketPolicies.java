package com.bemacro.integration.scm.bitbucket;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;

public final class BitbucketPolicies {

    private BitbucketPolicies() {
    }

    public static FetchPolicy<PullRequestResponse> pullRequests(String workspace, String repoSlug) {
        return new FetchPolicy<>(
                ctx -> BitbucketEndpoint.PULL_REQUESTS.toUrl(null, workspace, repoSlug)
                        + "?state=OPEN&state=MERGED&state=DECLINED&pagelen=50",
                PaginationType.CURSOR,
                50,
                "values",
                ctx -> HeaderFactories.bearer(ctx.token()),
                (node, ctx) -> BitbucketMappers.toPullRequest(node, ctx),
                null,
                "next"
        );
    }

    public static FetchPolicy<RepositoryResponse> repositories(String workspace) {
        return new FetchPolicy<>(
                ctx -> BitbucketEndpoint.WORKSPACE_REPOS.toUrl(null)
                        .replace("{workspace}", workspace) + "?pagelen=100",
                PaginationType.CURSOR,
                100,
                "values",
                ctx -> HeaderFactories.bearer(ctx.token()),
                (node, ctx) -> BitbucketMappers.toRepository(node, ctx.jsonParser()),
                null,
                "next"
        );
    }

    public static FetchPolicy<OrganizationResponse> workspaces() {
        return new FetchPolicy<>(
                ctx -> BitbucketEndpoint.WORKSPACES.toUrl(null) + "?pagelen=100",
                PaginationType.CURSOR,
                100,
                "values",
                ctx -> HeaderFactories.bearer(ctx.token()),
                (node, ctx) -> BitbucketMappers.toWorkspace(node, ctx.jsonParser()),
                null,
                "next"
        );
    }
}
