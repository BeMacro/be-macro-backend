package com.bemacro.integration.cicd.gitlab;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

final class GitLabCiMappers {

    private GitLabCiMappers() {
    }

    static DeploymentResponse toDeployment(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String environment = node.path("environment").path("name").asText(null);
        String status = mapDeploymentStatus(node.path("status").asText("created"));
        String commitSha = node.path("deployable").path("pipeline").path("sha").asText(null);
        String triggeredBy = node.path("user").path("name").asText(null);

        return new DeploymentResponse(
                externalId,
                environment,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("created_at").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("updated_at").asText(null)),
                commitSha,
                null,
                null,
                triggeredBy,
                Map.of()
        );
    }

    static PipelineRunResponse toPipelineRun(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String ref = node.path("ref").asText(null);
        String status = mapPipelineStatus(node.path("status").asText("created"));
        String commitSha = node.path("sha").asText(null);
        String triggerType = node.path("source").asText(null);

        return new PipelineRunResponse(
                externalId,
                ref,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("created_at").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("updated_at").asText(null)),
                commitSha,
                ref,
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
        return switch (status) {
            case "success" -> "success";
            case "failed" -> "failure";
            case "running" -> "in_progress";
            case "created" -> "pending";
            case "canceled" -> "cancelled";
            default -> status;
        };
    }

    private static String mapPipelineStatus(String status) {
        return switch (status) {
            case "success" -> "success";
            case "failed" -> "failure";
            case "running" -> "in_progress";
            case "created", "pending", "waiting_for_resource", "preparing" -> "pending";
            case "canceled" -> "cancelled";
            case "skipped" -> "skipped";
            case "manual" -> "pending";
            default -> status;
        };
    }
}
