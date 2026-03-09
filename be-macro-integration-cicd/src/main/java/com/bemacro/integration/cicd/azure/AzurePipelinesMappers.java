package com.bemacro.integration.cicd.azure;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

final class AzurePipelinesMappers {

    private AzurePipelinesMappers() {
    }

    static DeploymentResponse toDeployment(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String environment = node.path("releaseEnvironment").path("name").asText(null);
        String status = mapDeploymentStatus(node.path("deploymentStatus").asText("notDeployed"));
        String commitSha = extractCommitSha(node);

        return new DeploymentResponse(
                externalId,
                environment,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("startedOn").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("completedOn").asText(null)),
                commitSha,
                null,
                null,
                null,
                Map.of()
        );
    }

    static PipelineRunResponse toBuild(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String pipelineName = node.path("definition").path("name").asText(null);
        String status = mapBuildResult(node.path("result").asText("none"));
        String commitSha = node.path("sourceVersion").asText(null);
        String branch = stripRefsHeads(node.path("sourceBranch").asText(null));
        String triggerType = node.path("reason").asText(null);

        return new PipelineRunResponse(
                externalId,
                pipelineName,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("startTime").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("finishTime").asText(null)),
                commitSha,
                branch,
                triggerType,
                List.of()
        );
    }

    static EnvironmentResponse toEnvironment(JsonNode node) {
        return new EnvironmentResponse(
                node.path("id").asText(),
                node.path("name").asText(),
                "environment"
        );
    }

    private static String mapDeploymentStatus(String status) {
        return switch (status.toLowerCase()) {
            case "succeeded" -> "success";
            case "failed" -> "failure";
            case "inprogress" -> "in_progress";
            case "notdeployed" -> "pending";
            case "partiallysucceeded" -> "failure";
            default -> status;
        };
    }

    private static String mapBuildResult(String result) {
        return switch (result.toLowerCase()) {
            case "succeeded" -> "success";
            case "failed" -> "failure";
            case "canceled" -> "cancelled";
            case "partiallysucceeded" -> "failure";
            case "none" -> "in_progress";
            default -> result;
        };
    }

    private static String extractCommitSha(JsonNode node) {
        JsonNode artifacts = node.path("release").path("artifacts");
        if (artifacts.isArray() && !artifacts.isEmpty()) {
            return artifacts.get(0)
                    .path("definitionReference")
                    .path("version")
                    .path("id").asText(null);
        }
        return null;
    }

    private static String stripRefsHeads(String branch) {
        if (branch == null) {
            return null;
        }
        if (branch.startsWith("refs/heads/")) {
            return branch.substring("refs/heads/".length());
        }
        return branch;
    }
}
