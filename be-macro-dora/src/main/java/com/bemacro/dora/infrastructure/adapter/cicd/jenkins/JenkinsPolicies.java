package com.bemacro.dora.infrastructure.adapter.cicd.jenkins;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;
import com.fasterxml.jackson.databind.JsonNode;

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
                (JsonNode node, FetchContext ctx) ->
                        JenkinsMappers.toPipelineRun(node, jobName),
                null,
                null
        );
    }
}