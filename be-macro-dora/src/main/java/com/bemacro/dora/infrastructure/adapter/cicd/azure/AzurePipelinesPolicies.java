package com.bemacro.dora.infrastructure.adapter.cicd.azure;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;

import java.time.Instant;

final class AzurePipelinesPolicies {

    private AzurePipelinesPolicies() {
    }

    static FetchPolicy<DeploymentResponse> deployments(String org, String project,
                                                        Instant since, Instant until) {
        StringBuilder urlBuilder = new StringBuilder()
                .append("https://vsrm.dev.azure.com/")
                .append(org).append("/").append(project)
                .append("/_apis/release/deployments?api-version=7.0&$top=100");

        if (since != null) {
            urlBuilder.append("&minStartedTime=").append(since.toString());
        }
        if (until != null) {
            urlBuilder.append("&maxStartedTime=").append(until.toString());
        }

        String baseUrl = urlBuilder.toString();

        return new FetchPolicy<>(
                context -> baseUrl,
                PaginationType.OFFSET,
                100,
                "value",
                context -> HeaderFactories.basicAuth(context.token()),
                AzurePipelinesMappers::toDeployment,
                null,
                null
        );
    }

    static FetchPolicy<PipelineRunResponse> builds(String org, String project) {
        return new FetchPolicy<>(
                context -> "https://dev.azure.com/" + org + "/" + project
                        + "/_apis/build/builds?api-version=7.0&$top=100",
                PaginationType.OFFSET,
                100,
                "value",
                context -> HeaderFactories.basicAuth(context.token()),
                AzurePipelinesMappers::toBuild,
                null,
                null
        );
    }

    static FetchPolicy<EnvironmentResponse> environments(String org, String project) {
        return new FetchPolicy<>(
                context -> "https://dev.azure.com/" + org + "/" + project
                        + "/_apis/pipelines/environments?api-version=7.0",
                PaginationType.PAGE,
                100,
                "value",
                context -> HeaderFactories.basicAuth(context.token()),
                (node, context) -> AzurePipelinesMappers.toEnvironment(node),
                null,
                null
        );
    }
}