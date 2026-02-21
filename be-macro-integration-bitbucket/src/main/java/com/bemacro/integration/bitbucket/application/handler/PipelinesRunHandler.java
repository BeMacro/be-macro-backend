package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineStageResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching pipeline runs from Bitbucket Pipelines API.
 * Uses /2.0/repositories/{workspace}/{repo_slug}/pipelines endpoint.
 */
@Slf4j
@Component("bitbucketPipelinesRunHandler")
@RequiredArgsConstructor
public class PipelinesRunHandler {

    private static final String API_BASE_URL = "https://api.bitbucket.org";
    private static final int PAGE_SIZE = 50;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pipeline runs for a Bitbucket repository.
     *
     * @param token   Bitbucket access token
     * @param project workspace/repo_slug format
     * @param since   fetch pipelines created after this timestamp
     * @param until   fetch pipelines created before this timestamp
     * @return list of pipeline run responses
     */
    public List<PipelineRunResponse> fetchPipelines(String token, String project,
                                                     Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'workspace/repo_slug'", project);
            return Collections.emptyList();
        }

        String workspace = parts[0];
        String repoSlug = parts[1];
        List<PipelineRunResponse> pipelines = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String nextUrl = API_BASE_URL + "/2.0/repositories/" + workspace + "/" + repoSlug
                + "/pipelines?pagelen=" + PAGE_SIZE + "&sort=-created_on";

        while (nextUrl != null) {
            try {
                String response = httpClient.get(nextUrl, headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode valuesNode = responseNode.get("values");

                if (valuesNode == null || !valuesNode.isArray()) {
                    break;
                }

                boolean reachedBefore = false;
                for (JsonNode pipelineNode : valuesNode) {
                    Instant createdOn = parseTimestamp(jsonParser.getString(pipelineNode, "created_on"));

                    // Skip if pipeline is newer than until
                    if (until != null && createdOn != null && createdOn.isAfter(until)) {
                        continue;
                    }

                    // Stop if pipeline is older than since (sorted descending)
                    if (since != null && createdOn != null && createdOn.isBefore(since)) {
                        reachedBefore = true;
                        break;
                    }

                    PipelineRunResponse pipeline = parsePipeline(pipelineNode);
                    if (pipeline != null) {
                        pipelines.add(pipeline);
                    }
                }

                if (reachedBefore) {
                    break;
                }

                // Get next page
                if (responseNode.has("next") && !responseNode.get("next").isNull()) {
                    nextUrl = responseNode.get("next").asText();
                } else {
                    nextUrl = null;
                }

            } catch (Exception e) {
                log.error("Failed to fetch Bitbucket pipelines for {}", project, e);
                nextUrl = null;
            }
        }

        log.info("Fetched {} pipelines for {}", pipelines.size(), project);
        return pipelines;
    }

    private PipelineRunResponse parsePipeline(JsonNode node) {
        try {
            String externalId = jsonParser.getString(node, "uuid");
            if (externalId != null) {
                externalId = externalId.replace("{", "").replace("}", "");
            }

            // Pipeline status
            String status = "unknown";
            Instant completedAt = null;
            if (node.has("state") && !node.get("state").isNull()) {
                JsonNode stateNode = node.get("state");
                status = jsonParser.getString(stateNode, "name");
                // Check for result sub-state
                if (stateNode.has("result") && !stateNode.get("result").isNull()) {
                    JsonNode resultNode = stateNode.get("result");
                    String resultName = jsonParser.getString(resultNode, "name");
                    if (resultName != null) {
                        status = mapPipelineStatus(resultName);
                    }
                }
                if (stateNode.has("stage") && !stateNode.get("stage").isNull()) {
                    JsonNode stageNode = stateNode.get("stage");
                    String stageName = jsonParser.getString(stageNode, "name");
                    if (stageName != null && "unknown".equals(status)) {
                        status = stageName;
                    }
                }
            }

            Instant createdOn = parseTimestamp(jsonParser.getString(node, "created_on"));
            completedAt = parseTimestamp(jsonParser.getString(node, "completed_on"));

            // Target info (branch, commit)
            String commitSha = null;
            String branch = null;
            String triggerType = null;
            String pipelineName = null;
            if (node.has("target") && !node.get("target").isNull()) {
                JsonNode target = node.get("target");
                triggerType = jsonParser.getString(target, "type");

                if (target.has("ref_name")) {
                    branch = jsonParser.getString(target, "ref_name");
                }
                if (target.has("commit") && !target.get("commit").isNull()) {
                    commitSha = jsonParser.getString(target.get("commit"), "hash");
                }
                if (target.has("selector") && !target.get("selector").isNull()) {
                    pipelineName = jsonParser.getString(target.get("selector"), "pattern");
                }
            }

            if (pipelineName == null && branch != null) {
                pipelineName = branch;
            }

            // Bitbucket doesn't return stages in the pipeline list endpoint
            List<PipelineStageResponse> stages = Collections.emptyList();

            return new PipelineRunResponse(
                    externalId,
                    pipelineName,
                    status,
                    createdOn,
                    completedAt,
                    commitSha,
                    branch,
                    triggerType,
                    stages
            );
        } catch (Exception e) {
            log.warn("Failed to parse Bitbucket pipeline node", e);
            return null;
        }
    }

    private String mapPipelineStatus(String resultName) {
        if (resultName == null) return "unknown";
        return switch (resultName.toUpperCase()) {
            case "SUCCESSFUL" -> "success";
            case "FAILED" -> "failure";
            case "ERROR" -> "error";
            case "STOPPED" -> "cancelled";
            case "EXPIRED" -> "expired";
            default -> resultName.toLowerCase();
        };
    }

    private String[] splitProject(String project) {
        if (project == null || !project.contains("/")) {
            return null;
        }
        String[] parts = project.split("/", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return null;
        }
        return parts;
    }

    private Instant parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) return null;
        try {
            return Instant.parse(timestamp);
        } catch (Exception e) {
            log.warn("Failed to parse timestamp: {}", timestamp);
            return null;
        }
    }

    private HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
