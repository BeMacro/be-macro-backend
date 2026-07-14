package com.bemacro.git.infrastructure.adapter.scm.bitbucket;

import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;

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