package com.bemacro.integration.cicd.jenkins;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineStageResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class JenkinsMappers {

    private JenkinsMappers() {
    }

    static DeploymentResponse toBuild(JsonNode node) {
        String externalId = node.path("number").asText();
        String status = mapBuildResult(node.path("result").asText(null));
        long timestamp = node.path("timestamp").asLong(0);
        long duration = node.path("duration").asLong(0);
        Instant startedAt = IntegrationParseUtils.parseEpochMillis(timestamp);
        Instant completedAt = (timestamp > 0 && duration > 0)
                ? IntegrationParseUtils.parseEpochMillis(timestamp + duration) : null;
        String commitSha = extractCommitSha(node);

        return new DeploymentResponse(
                externalId,
                null,
                status,
                startedAt,
                completedAt,
                commitSha,
                null,
                null,
                null,
                Map.of()
        );
    }

    /**
     * Mapper variant compatible with FetchPolicy BiFunction signature.
     */
    static DeploymentResponse toBuildFromPolicy(JsonNode node, FetchContext context) {
        return toBuild(node);
    }

    static PipelineRunResponse toPipelineRun(JsonNode node, String jobName) {
        String externalId = node.path("id").asText();
        String status = mapWfapiStatus(node.path("status").asText("IN_PROGRESS"));
        long startTimeMillis = node.path("startTimeMillis").asLong(0);
        long endTimeMillis = node.path("endTimeMillis").asLong(0);

        List<PipelineStageResponse> stages = parseStages(node);

        return new PipelineRunResponse(
                externalId,
                jobName,
                status,
                IntegrationParseUtils.parseEpochMillis(startTimeMillis),
                IntegrationParseUtils.parseEpochMillis(endTimeMillis),
                null,
                null,
                null,
                stages
        );
    }

    private static List<PipelineStageResponse> parseStages(JsonNode node) {
        JsonNode stagesNode = node.path("stages");
        if (!stagesNode.isArray()) {
            return List.of();
        }

        List<PipelineStageResponse> stages = new ArrayList<>();
        for (JsonNode stageNode : stagesNode) {
            stages.add(toPipelineStage(stageNode));
        }
        return stages;
    }

    private static PipelineStageResponse toPipelineStage(JsonNode node) {
        String name = node.path("name").asText();
        String status = mapWfapiStatus(node.path("status").asText("IN_PROGRESS"));
        long startTimeMillis = node.path("startTimeMillis").asLong(0);
        long durationMillis = node.path("durationMillis").asLong(0);

        Instant startedAt = IntegrationParseUtils.parseEpochMillis(startTimeMillis);
        Instant completedAt = (startTimeMillis > 0 && durationMillis > 0)
                ? IntegrationParseUtils.parseEpochMillis(startTimeMillis + durationMillis) : null;

        return new PipelineStageResponse(name, status, startedAt, completedAt);
    }

    private static String mapBuildResult(String result) {
        if (result == null) {
            return "in_progress";
        }
        return switch (result.toUpperCase()) {
            case "SUCCESS" -> "success";
            case "FAILURE" -> "failure";
            case "UNSTABLE" -> "failure";
            case "ABORTED" -> "cancelled";
            case "NOT_BUILT" -> "skipped";
            default -> result.toLowerCase();
        };
    }

    private static String mapWfapiStatus(String status) {
        return switch (status.toUpperCase()) {
            case "SUCCESS" -> "success";
            case "FAILED" -> "failure";
            case "IN_PROGRESS" -> "in_progress";
            case "PAUSED_PENDING_INPUT" -> "pending";
            case "NOT_EXECUTED" -> "skipped";
            case "ABORTED" -> "cancelled";
            default -> status.toLowerCase();
        };
    }

    private static String extractCommitSha(JsonNode node) {
        JsonNode actions = node.path("actions");
        if (actions.isArray()) {
            for (JsonNode action : actions) {
                String sha = action.path("lastBuiltRevision").path("SHA1").asText(null);
                if (sha != null) {
                    return sha;
                }
            }
        }
        return null;
    }
}
