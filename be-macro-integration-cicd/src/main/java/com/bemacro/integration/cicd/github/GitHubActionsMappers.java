package com.bemacro.integration.cicd.github;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

final class GitHubActionsMappers {

    private GitHubActionsMappers() {
    }

    static DeploymentResponse toDeployment(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String environment = node.path("environment").asText();
        String status = mapDeploymentStatus(node);
        String commitSha = node.path("sha").asText(null);
        String triggeredBy = node.path("creator").path("login").asText(null);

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

    static PipelineRunResponse toWorkflowRun(JsonNode node, FetchContext context) {
        String externalId = node.path("id").asText();
        String pipelineName = node.path("name").asText(null);
        String status = mapWorkflowRunStatus(node);
        String commitSha = node.path("head_sha").asText(null);
        String branch = node.path("head_branch").asText(null);
        String triggerType = node.path("event").asText(null);

        return new PipelineRunResponse(
                externalId,
                pipelineName,
                status,
                IntegrationParseUtils.parseTimestamp(node.path("run_started_at").asText(null)),
                IntegrationParseUtils.parseTimestamp(node.path("updated_at").asText(null)),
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

    private static String mapDeploymentStatus(JsonNode node) {
        String status = node.path("status").asText("pending");

        return switch (status) {
            case "success" -> "success";
            case "failure", "error" -> "failure";
            case "inactive" -> "inactive";
            case "in_progress" -> "in_progress";
            case "queued", "pending" -> "pending";
            default -> status;
        };
    }

    private static String mapWorkflowRunStatus(JsonNode node) {
        String conclusion = node.path("conclusion").asText(null);
        if (conclusion != null && !conclusion.isBlank() && !"null".equals(conclusion)) {
            return switch (conclusion) {
                case "success" -> "success";
                case "failure" -> "failure";
                case "cancelled" -> "cancelled";
                case "skipped" -> "skipped";
                case "timed_out" -> "failure";
                default -> conclusion;
            };
        }

        String status = node.path("status").asText("pending");
        return switch (status) {
            case "completed" -> "success";
            case "in_progress" -> "in_progress";
            case "queued" -> "pending";
            default -> status;
        };
    }
}
