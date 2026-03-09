package com.bemacro.integration.scm.gitlab;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;

public final class GitLabPolicies {

    private GitLabPolicies() {
    }

    public static FetchPolicy<PullRequestResponse> mergeRequests(String projectId, String state) {
        String mrState = (state != null && !state.isBlank()) ? state : "all";
        return new FetchPolicy<>(
                ctx -> GitLabEndpoint.MERGE_REQUESTS.toUrl(ctx.baseUrl(), projectId)
                        + "?state=" + mrState + "&with_stats=true&per_page=100&order_by=updated_at&sort=desc",
                PaginationType.PAGE,
                100,
                null,
                ctx -> HeaderFactories.privateToken(ctx.token()),
                (node, ctx) -> GitLabMappers.toMergeRequest(node, ctx),
                null,
                null
        );
    }

    public static FetchPolicy<RepositoryResponse> groupRepositories(String groupId) {
        return new FetchPolicy<>(
                ctx -> GitLabEndpoint.GROUP_PROJECTS.toUrl(ctx.baseUrl())
                        .replace("{groupId}", groupId)
                        + "?per_page=100&order_by=updated_at&include_subgroups=true",
                PaginationType.PAGE,
                100,
                null,
                ctx -> HeaderFactories.privateToken(ctx.token()),
                (node, ctx) -> GitLabMappers.toRepository(node, ctx.jsonParser()),
                null,
                null
        );
    }

    public static FetchPolicy<RepositoryResponse> userRepositories(String userId) {
        return new FetchPolicy<>(
                ctx -> GitLabEndpoint.USER_PROJECTS.toUrl(ctx.baseUrl())
                        .replace("{userId}", userId)
                        + "?per_page=100&order_by=updated_at",
                PaginationType.PAGE,
                100,
                null,
                ctx -> HeaderFactories.privateToken(ctx.token()),
                (node, ctx) -> GitLabMappers.toRepository(node, ctx.jsonParser()),
                null,
                null
        );
    }
}
