package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching deployments from Bitbucket Pipelines API.
 * Uses /2.0/repositories/{workspace}/{repo_slug}/deployments endpoint.
 */
@Slf4j
@Component("bitbucketPipelinesDeploymentHandler")
@RequiredArgsConstructor
public class PipelinesDeploymentHandler {

    private static final String API_BASE_URL = "https://api.bitbucket.org";
    private static final int PAGE_SIZE = 50;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch deployments for a Bitbucket repository.
     *
     * @param token       Bitbucket access token
     * @param project     workspace/repo_slug format
     * @param environment environment filter (null = all)
     * @param since       fetch deployments after this timestamp
     * @param until       fetch deployments before this timestamp
     * @return list of deployment responses
     */
    public List<DeploymentResponse> fetchDeployments(String token, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'workspace/repo_slug'", project);
            return Collections.emptyList();
        }

        String workspace = parts[0];
        String repoSlug = parts[1];
        List<DeploymentResponse> deployments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String nextUrl = API_BASE_URL + "/2.0/repositories/" + workspace + "/" + repoSlug
                + "/deployments?pagelen=" + PAGE_SIZE;

        if (environment != null && !environment.isBlank()) {
            nextUrl += "&environment.name=" + environment;
        }

        while (nextUrl != null) {
            try {
                String response = httpClient.get(nextUrl, headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode valuesNode = responseNode.get("values");

                if (valuesNode == null || !valuesNode.isArray()) {
                    break;
                }

                for (JsonNode deploymentNode : valuesNode) {
                    DeploymentResponse deployment = parseDeployment(deploymentNode, since, until);
                    if (deployment != null) {
                        deployments.add(deployment);
                    }
                }

                // Get next page
                if (responseNode.has("next") && !responseNode.get("next").isNull()) {
                    nextUrl = responseNode.get("next").asText();
                } else {
                    nextUrl = null;
                }

            } catch (Exception e) {
                log.error("Failed to fetch Bitbucket deployments for {}", project, e);
                nextUrl = null;
            }
        }

        log.info("Fetched {} deployments for {}", deployments.size(), project);
        return deployments;
    }

    private DeploymentResponse parseDeployment(JsonNode node, Instant since, Instant until) {
        try {
            String externalId = jsonParser.getString(node, "uuid");
            if (externalId != null) {
                externalId = externalId.replace("{", "").replace("}", "");
            }

            // Environment
            String env = null;
            if (node.has("environment") && !node.get("environment").isNull()) {
                env = jsonParser.getString(node.get("environment"), "name");
            }

            // State
            String status = null;
            Instant completedAt = null;
            if (node.has("state") && !node.get("state").isNull()) {
                JsonNode stateNode = node.get("state");
                status = jsonParser.getString(stateNode, "name");
                if (stateNode.has("completed_on")) {
                    completedAt = parseTimestamp(jsonParser.getString(stateNode, "completed_on"));
                }
                // Map nested status if available
                if (stateNode.has("status") && !stateNode.get("status").isNull()) {
                    JsonNode statusNode = stateNode.get("status");
                    String statusName = jsonParser.getString(statusNode, "name");
                    if (statusName != null) {
                        status = statusName;
                    }
                }
            }

            // Pipeline reference
            String pipelineRunId = null;
            String commitSha = null;
            if (node.has("release") && !node.get("release").isNull()) {
                JsonNode release = node.get("release");
                if (release.has("commit") && !release.get("commit").isNull()) {
                    commitSha = jsonParser.getString(release.get("commit"), "hash");
                }
                if (release.has("pipeline") && !release.get("pipeline").isNull()) {
                    String pipelineUuid = jsonParser.getString(release.get("pipeline"), "uuid");
                    if (pipelineUuid != null) {
                        pipelineRunId = pipelineUuid.replace("{", "").replace("}", "");
                    }
                }
            }

            Instant startedAt = parseTimestamp(jsonParser.getString(node, "created_on"));

            // Filter by date range (client-side since Bitbucket API has limited filtering)
            if (since != null && startedAt != null && startedAt.isBefore(since)) {
                return null;
            }
            if (until != null && startedAt != null && startedAt.isAfter(until)) {
                return null;
            }

            Map<String, Object> metadata = new HashMap<>();
            if (node.has("version")) {
                metadata.put("version", node.get("version").asInt());
            }

            return new DeploymentResponse(
                    externalId,
                    env,
                    status,
                    startedAt,
                    completedAt,
                    commitSha,
                    null, // pipelineName
                    pipelineRunId,
                    null, // triggeredBy - not directly available
                    metadata
            );
        } catch (Exception e) {
            log.warn("Failed to parse Bitbucket deployment node", e);
            return null;
        }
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
