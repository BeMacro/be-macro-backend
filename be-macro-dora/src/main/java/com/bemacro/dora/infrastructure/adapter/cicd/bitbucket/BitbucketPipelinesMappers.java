package com.bemacro.dora.infrastructure.adapter.cicd.bitbucket;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.parser.IntegrationParseUtils;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

final class BitbucketPipelinesMappers {

    private BitbucketPipelinesMappers() {
    }

    static DeploymentResponse toDeployment(JsonNode node, FetchContext context) {
        String externalId = node.path("uuid").asText();
        String environment = node.path("environment").path("name").asText(null);
        String status = mapDeploymentStatus(node);
        String commitSha = node.path("commit").path("hash").asText(null);

        return new DeploymentResponse(
                externalId,
                environment,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("created_on").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("completed_on").asText(null)),
                commitSha,
                null,
                null,
                null,
                Map.of()
        );
    }

    static PipelineRunResponse toPipelineRun(JsonNode node, FetchContext context) {
        String externalId = node.path("uuid").asText();
        String refName = node.path("target").path("ref_name").asText(null);
        String status = mapPipelineRunStatus(node);
        String commitSha = node.path("target").path("commit").path("hash").asText(null);

        return new PipelineRunResponse(
                externalId,
                refName,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("created_on").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("completed_on").asText(null)),
                commitSha,
                refName,
                null,
                List.of()
        );
    }

    static EnvironmentResponse toEnvironment(JsonNode node) {
        return new EnvironmentResponse(
                node.path("uuid").asText(),
                node.path("name").asText(),
                "environment"
        );
    }

    private static String mapDeploymentStatus(JsonNode node) {
        String stateName = node.path("state").path("name").asText("PENDING");

        return switch (stateName.toUpperCase()) {
            case "COMPLETED" -> mapCompletedResult(node);
            case "IN_PROGRESS" -> "in_progress";
            case "PENDING" -> "pending";
            case "UNDEPLOYED" -> "inactive";
            default -> stateName.toLowerCase();
        };
    }

    private static String mapCompletedResult(JsonNode node) {
        String resultName = node.path("state").path("result").path("name").asText("SUCCESSFUL");

        return switch (resultName.toUpperCase()) {
            case "SUCCESSFUL" -> "success";
            case "FAILED" -> "failure";
            case "STOPPED" -> "cancelled";
            default -> resultName.toLowerCase();
        };
    }

    private static String mapPipelineRunStatus(JsonNode node) {
        String stateName = node.path("state").path("name").asText("PENDING");

        return switch (stateName.toUpperCase()) {
            case "COMPLETED" -> mapPipelineCompletedResult(node);
            case "RUNNING" -> "in_progress";
            case "PENDING" -> "pending";
            case "HALTED" -> "cancelled";
            default -> stateName.toLowerCase();
        };
    }

    private static String mapPipelineCompletedResult(JsonNode node) {
        String resultName = node.path("state").path("result").path("name").asText("SUCCESSFUL");

        return switch (resultName.toUpperCase()) {
            case "SUCCESSFUL" -> "success";
            case "FAILED", "ERROR" -> "failure";
            case "STOPPED" -> "cancelled";
            default -> resultName.toLowerCase();
        };
    }
}