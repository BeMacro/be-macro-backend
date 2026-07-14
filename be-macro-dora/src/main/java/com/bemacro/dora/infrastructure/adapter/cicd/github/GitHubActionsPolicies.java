package com.bemacro.dora.infrastructure.adapter.cicd.github;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

final class GitHubActionsPolicies {

    private GitHubActionsPolicies() {
    }

    static FetchPolicy<DeploymentResponse> deployments(String owner, String repo) {
        return new FetchPolicy<>(
                context -> context.baseUrl() + "/repos/" + owner + "/" + repo + "/deployments?per_page=100",
                PaginationType.PAGE,
                100,
                null,
                context -> createGitHubHeaders(context.token()),
                GitHubActionsMappers::toDeployment,
                null,
                null
        );
    }

    static FetchPolicy<PipelineRunResponse> workflowRuns(String owner, String repo) {
        return new FetchPolicy<>(
                context -> context.baseUrl() + "/repos/" + owner + "/" + repo + "/actions/runs?per_page=100",
                PaginationType.PAGE,
                100,
                "workflow_runs",
                context -> createGitHubHeaders(context.token()),
                GitHubActionsMappers::toWorkflowRun,
                null,
                null
        );
    }

    static FetchPolicy<EnvironmentResponse> environments(String owner, String repo) {
        return new FetchPolicy<>(
                context -> context.baseUrl() + "/repos/" + owner + "/" + repo + "/environments?per_page=30",
                PaginationType.PAGE,
                30,
                "environments",
                context -> createGitHubHeaders(context.token()),
                (node, context) -> GitHubActionsMappers.toEnvironment(node),
                null,
                null
        );
    }

    private static HttpHeaders createGitHubHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}