package com.bemacro.integration.scm.github;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import org.springframework.http.HttpHeaders;

public final class GitHubPolicies {

    private GitHubPolicies() {
    }

    public static FetchPolicy<PullRequestResponse> pullRequests(String owner, String repo, String state) {
        String prState = (state != null && !state.isBlank()) ? state : "all";
        return new FetchPolicy<>(
                ctx -> GitHubEndpoint.PULL_REQUESTS.toUrl(null, owner, repo)
                        + "?state=" + prState + "&per_page=100&sort=updated&direction=desc",
                PaginationType.PAGE,
                100,
                null,
                ctx -> githubHeaders(ctx.token()),
                (node, ctx) -> GitHubMappers.toPullRequest(node, ctx, owner, repo),
                null,
                null
        );
    }

    public static FetchPolicy<RepositoryResponse> accessibleRepositories() {
        return new FetchPolicy<>(
                ctx -> GitHubEndpoint.AUTHENTICATED_USER_REPOS.toUrl(null)
                        + "?per_page=100&sort=full_name&direction=asc",
                PaginationType.PAGE,
                100,
                null,
                ctx -> githubHeaders(ctx.token()),
                (node, ctx) -> GitHubMappers.toRepository(node, ctx.jsonParser()),
                null,
                null
        );
    }

    static HttpHeaders githubHeaders(String token) {
        HttpHeaders headers = HeaderFactories.bearer(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
