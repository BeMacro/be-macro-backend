package com.bemacro.git.infrastructure.adapter.scm.github;

import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;

public final class GitHubPolicies {

    private GitHubPolicies() {
    }

    public static FetchPolicy<PullRequestResponse> pullRequests(String owner, String repo, String state) {
        String prState = StringUtils.isNotBlank(state) ? state : "all";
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

    public static FetchPolicy<RepositoryResponse> userRepositories(String username) {
        return new FetchPolicy<>(
                ctx -> GitHubEndpoint.USER_REPOS.toUrl(null).replace("{username}", username)
                        + "?per_page=100&sort=updated&direction=desc",
                PaginationType.PAGE,
                100,
                null,
                ctx -> githubHeaders(ctx.token()),
                (node, ctx) -> GitHubMappers.toRepository(node, ctx.jsonParser()),
                null,
                null
        );
    }

    public static FetchPolicy<RepositoryResponse> organizationRepositories(String org) {
        return new FetchPolicy<>(
                ctx -> GitHubEndpoint.ORG_REPOS.toUrl(null).replace("{org}", org)
                        + "?per_page=100&sort=updated&direction=desc",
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