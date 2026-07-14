package com.bemacro.dora.infrastructure.adapter.cicd.bitbucket;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;

final class BitbucketPipelinesPolicies {

    private static final String BITBUCKET_API = "https://api.bitbucket.org/2.0";

    private BitbucketPipelinesPolicies() {
    }

    static FetchPolicy<DeploymentResponse> deployments(String workspace, String repoSlug) {
        return new FetchPolicy<>(
                context -> BITBUCKET_API + "/repositories/" + workspace + "/" + repoSlug
                        + "/deployments?pagelen=50",
                PaginationType.CURSOR,
                50,
                "values",
                context -> HeaderFactories.bearer(context.token()),
                BitbucketPipelinesMappers::toDeployment,
                null,
                "next"
        );
    }

    static FetchPolicy<PipelineRunResponse> pipelineRuns(String workspace, String repoSlug) {
        return new FetchPolicy<>(
                context -> BITBUCKET_API + "/repositories/" + workspace + "/" + repoSlug
                        + "/pipelines?pagelen=50&sort=-created_on",
                PaginationType.CURSOR,
                50,
                "values",
                context -> HeaderFactories.bearer(context.token()),
                BitbucketPipelinesMappers::toPipelineRun,
                null,
                "next"
        );
    }

    static FetchPolicy<EnvironmentResponse> environments(String workspace, String repoSlug) {
        return new FetchPolicy<>(
                context -> BITBUCKET_API + "/repositories/" + workspace + "/" + repoSlug
                        + "/environments?pagelen=100",
                PaginationType.CURSOR,
                100,
                "values",
                context -> HeaderFactories.bearer(context.token()),
                (node, context) -> BitbucketPipelinesMappers.toEnvironment(node),
                null,
                "next"
        );
    }
}