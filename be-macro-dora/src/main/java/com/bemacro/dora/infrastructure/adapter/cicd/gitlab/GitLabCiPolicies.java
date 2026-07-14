package com.bemacro.dora.infrastructure.adapter.cicd.gitlab;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;

final class GitLabCiPolicies {

    private GitLabCiPolicies() {
    }

    static FetchPolicy<DeploymentResponse> deployments(String baseUrl, String encodedProjectPath) {
        return new FetchPolicy<>(
                context -> baseUrl + "/api/v4/projects/" + encodedProjectPath + "/deployments?per_page=100",
                PaginationType.PAGE,
                100,
                null,
                context -> HeaderFactories.privateToken(context.token()),
                GitLabCiMappers::toDeployment,
                null,
                null
        );
    }

    static FetchPolicy<PipelineRunResponse> pipelines(String baseUrl, String encodedProjectPath) {
        return new FetchPolicy<>(
                context -> baseUrl + "/api/v4/projects/" + encodedProjectPath + "/pipelines?per_page=100",
                PaginationType.PAGE,
                100,
                null,
                context -> HeaderFactories.privateToken(context.token()),
                GitLabCiMappers::toPipelineRun,
                null,
                null
        );
    }

    static FetchPolicy<EnvironmentResponse> environments(String baseUrl, String encodedProjectPath) {
        return new FetchPolicy<>(
                context -> baseUrl + "/api/v4/projects/" + encodedProjectPath + "/environments?per_page=100",
                PaginationType.PAGE,
                100,
                null,
                context -> HeaderFactories.privateToken(context.token()),
                (node, context) -> GitLabCiMappers.toEnvironment(node),
                null,
                null
        );
    }
}