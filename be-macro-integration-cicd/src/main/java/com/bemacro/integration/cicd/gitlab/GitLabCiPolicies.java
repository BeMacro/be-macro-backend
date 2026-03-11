package com.bemacro.integration.cicd.gitlab;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;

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
