package com.bemacro.integration.azure.scm.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching deployments from Azure DevOps Release Management API.
 * Uses https://vsrm.dev.azure.com/{org}/{project}/_apis/release/deployments endpoint.
 */
@Slf4j
@Component("azurePipelineDeploymentHandler")
@RequiredArgsConstructor
public class PipelineDeploymentHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch deployments from Azure DevOps Release Management.
     *
     * @param token       Azure DevOps PAT
     * @param project     org/project format
     * @param environment environment filter (null = all)
     * @param since       fetch deployments started after this timestamp
     * @param until       fetch deployments started before this timestamp
     * @return list of deployment responses
     */
    public List<DeploymentResponse> fetchDeployments(String token, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'org/project'", project);
            return Collections.emptyList();
        }

        String org = parts[0];
        String projectName = parts[1];
        List<DeploymentResponse> deployments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int top = PAGE_SIZE;
        int continuationToken = 0;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder("https://vsrm.dev.azure.com/")
                        .append(org).append("/").append(projectName)
                        .append("/_apis/release/deployments?api-version=7.0")
                        .append("&$top=").append(top);

                if (since != null) {
                    urlBuilder.append("&minStartedTime=")
                            .append(DateTimeFormatter.ISO_INSTANT.format(since));
                }
                if (until != null) {
                    urlBuilder.append("&maxStartedTime=")
                            .append(DateTimeFormatter.ISO_INSTANT.format(until));
                }
                if (continuationToken > 0) {
                    urlBuilder.append("&continuationToken=").append(continuationToken);
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode valuesNode = responseNode.get("value");

                if (valuesNode == null || !valuesNode.isArray() || valuesNode.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode deploymentNode : valuesNode) {
                    DeploymentResponse deployment = parseDeployment(deploymentNode, environment);
                    if (deployment != null) {
                        deployments.add(deployment);
                    }
                }

                if (valuesNode.size() < top) {
                    hasMore = false;
                } else {
                    continuationToken += top;
                }

            } catch (Exception e) {
                log.error("Failed to fetch Azure Pipelines deployments for {}", project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} deployments for {}", deployments.size(), project);
        return deployments;
    }

    private DeploymentResponse parseDeployment(JsonNode node, String environmentFilter) {
        try {
            String externalId = String.valueOf(node.get("id").asInt());

            // Environment info
            String env = null;
            if (node.has("releaseEnvironment") && !node.get("releaseEnvironment").isNull()) {
                env = jsonParser.getString(node.get("releaseEnvironment"), "name");
            }

            // Filter by environment if specified
            if (environmentFilter != null && !environmentFilter.isBlank()
                    && env != null && !env.equalsIgnoreCase(environmentFilter)) {
                return null;
            }

            String status = mapDeploymentStatus(jsonParser.getString(node, "deploymentStatus"));
            Instant startedOn = parseTimestamp(jsonParser.getString(node, "startedOn"));
            Instant completedOn = parseTimestamp(jsonParser.getString(node, "completedOn"));

            String triggeredBy = null;
            if (node.has("requestedBy") && !node.get("requestedBy").isNull()) {
                triggeredBy = jsonParser.getString(node.get("requestedBy"), "displayName");
            }

            String pipelineName = null;
            String pipelineRunId = null;
            if (node.has("release") && !node.get("release").isNull()) {
                JsonNode release = node.get("release");
                pipelineName = jsonParser.getString(release, "name");
                pipelineRunId = String.valueOf(release.get("id").asInt());
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("operationStatus", jsonParser.getString(node, "operationStatus"));
            if (node.has("attempt")) {
                metadata.put("attempt", node.get("attempt").asInt());
            }

            return new DeploymentResponse(
                    externalId,
                    env,
                    status,
                    startedOn,
                    completedOn,
                    null, // commitSha - not directly available in release deployments
                    pipelineName,
                    pipelineRunId,
                    triggeredBy,
                    metadata
            );
        } catch (Exception e) {
            log.warn("Failed to parse Azure deployment node", e);
            return null;
        }
    }

    private String mapDeploymentStatus(String status) {
        if (status == null) return "unknown";
        return switch (status.toLowerCase()) {
            case "succeeded" -> "success";
            case "failed" -> "failure";
            case "inprogress" -> "in_progress";
            case "notdeployed" -> "not_deployed";
            case "partiallysucceeded" -> "partial_success";
            default -> status.toLowerCase();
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

    private HttpHeaders createAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
