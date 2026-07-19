package com.bemacro.git.infrastructure.adapter.scm.gitlab;

import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;
import org.apache.commons.lang3.StringUtils;

public final class GitLabPolicies {

    private GitLabPolicies() {
    }

    public static FetchPolicy<PullRequestResponse> mergeRequests(String projectId, String state) {
        String mrState = StringUtils.isNotBlank(state) ? state : "all";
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