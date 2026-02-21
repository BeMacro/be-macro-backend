package com.bemacro.integration.azure.scm.application.handler;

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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching builds (pipeline runs) from Azure DevOps Build API.
 * Uses https://dev.azure.com/{org}/{project}/_apis/build/builds endpoint.
 */
@Slf4j
@Component("azurePipelineRunHandler")
@RequiredArgsConstructor
public class PipelineRunHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch builds (pipeline runs) from Azure DevOps.
     *
     * @param token   Azure DevOps PAT
     * @param project org/project format
     * @param since   fetch builds started after this timestamp
     * @param until   fetch builds started before this timestamp
     * @return list of pipeline run responses
     */
    public List<PipelineRunResponse> fetchBuilds(String token, String project,
                                                  Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'org/project'", project);
            return Collections.emptyList();
        }

        String org = parts[0];
        String projectName = parts[1];
        List<PipelineRunResponse> builds = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int top = PAGE_SIZE;
        String continuationToken = null;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder("https://dev.azure.com/")
                        .append(org).append("/").append(projectName)
                        .append("/_apis/build/builds?api-version=7.0")
                        .append("&$top=").append(top);

                if (since != null) {
                    urlBuilder.append("&minTime=")
                            .append(DateTimeFormatter.ISO_INSTANT.format(since));
                }
                if (until != null) {
                    urlBuilder.append("&maxTime=")
                            .append(DateTimeFormatter.ISO_INSTANT.format(until));
                }
                if (continuationToken != null) {
                    urlBuilder.append("&continuationToken=").append(continuationToken);
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode valuesNode = responseNode.get("value");

                if (valuesNode == null || !valuesNode.isArray() || valuesNode.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode buildNode : valuesNode) {
                    PipelineRunResponse build = parseBuild(buildNode);
                    if (build != null) {
                        builds.add(build);
                    }
                }

                if (valuesNode.size() < top) {
                    hasMore = false;
                } else {
                    // Azure uses continuation token from response headers typically,
                    // but for simplicity we use skip-based pagination
                    continuationToken = String.valueOf(builds.size());
                }

            } catch (Exception e) {
                log.error("Failed to fetch Azure builds for {}", project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} builds for {}", builds.size(), project);
        return builds;
    }

    private PipelineRunResponse parseBuild(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asInt());

            String pipelineName = null;
            if (node.has("definition") && !node.get("definition").isNull()) {
                pipelineName = jsonParser.getString(node.get("definition"), "name");
            }

            String status = mapBuildStatus(
                    jsonParser.getString(node, "status"),
                    jsonParser.getString(node, "result")
            );
            Instant startTime = parseTimestamp(jsonParser.getString(node, "startTime"));
            Instant finishTime = parseTimestamp(jsonParser.getString(node, "finishTime"));

            String commitSha = jsonParser.getString(node, "sourceVersion");
            String branch = jsonParser.getString(node, "sourceBranch");
            if (branch != null && branch.startsWith("refs/heads/")) {
                branch = branch.substring("refs/heads/".length());
            }

            String triggerType = jsonParser.getString(node, "reason");

            // Azure Builds API doesn't return stages in the list endpoint
            List<PipelineStageResponse> stages = Collections.emptyList();

            return new PipelineRunResponse(
                    externalId,
                    pipelineName,
                    status,
                    startTime,
                    finishTime,
                    commitSha,
                    branch,
                    triggerType,
                    stages
            );
        } catch (Exception e) {
            log.warn("Failed to parse Azure build node", e);
            return null;
        }
    }

    private String mapBuildStatus(String status, String result) {
        if ("completed".equalsIgnoreCase(status)) {
            if (result != null) {
                return switch (result.toLowerCase()) {
                    case "succeeded" -> "success";
                    case "failed" -> "failure";
                    case "partiallysucceeded" -> "partial_success";
                    case "canceled" -> "cancelled";
                    default -> result.toLowerCase();
                };
            }
            return "completed";
        }
        if (status != null) {
            return switch (status.toLowerCase()) {
                case "inprogress" -> "in_progress";
                case "notstarted" -> "queued";
                case "postponed" -> "postponed";
                default -> status.toLowerCase();
            };
        }
        return "unknown";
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

    private HttpHeaders createAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
