package com.bemacro.integration.cicd.jenkins;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * FetchPolicy definitions for Jenkins.
 * Jenkins APIs are not truly paginated — results come in a single response.
 * These policies exist for consistency with other platform implementations.
 */
final class JenkinsPolicies {

    private JenkinsPolicies() {
    }

    static FetchPolicy<DeploymentResponse> builds(String baseUrl, String jobPath) {
        return new FetchPolicy<>(
                context -> baseUrl + jobPath
                        + "/api/json?tree=builds[number,result,timestamp,duration,url,actions[lastBuiltRevision[SHA1]]]",
                PaginationType.PAGE,
                1000,
                "builds",
                context -> {
                    String[] credentials = context.token().split(":", 2);
                    return HeaderFactories.jenkinsAuth(credentials[0],
                            credentials.length > 1 ? credentials[1] : "");
                },
                JenkinsMappers::toBuildFromPolicy,
                null,
                null
        );
    }

    static FetchPolicy<PipelineRunResponse> pipelineRuns(String baseUrl, String jobPath, String jobName) {
        return new FetchPolicy<>(
                context -> baseUrl + jobPath + "/wfapi/runs",
                PaginationType.PAGE,
                1000,
                null,
                context -> {
                    String[] credentials = context.token().split(":", 2);
                    return HeaderFactories.jenkinsAuth(credentials[0],
                            credentials.length > 1 ? credentials[1] : "");
                },
                (JsonNode node, com.bemacro.integration.core.infrastructure.engine.FetchContext ctx) ->
                        JenkinsMappers.toPipelineRun(node, jobName),
                null,
                null
        );
    }
}
