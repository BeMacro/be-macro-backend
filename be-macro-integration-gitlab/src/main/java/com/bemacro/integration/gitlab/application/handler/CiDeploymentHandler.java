package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching deployments from GitLab CI API.
 * Uses /api/v4/projects/{id}/deployments endpoint.
 */
@Slf4j
@Component("gitlabCiDeploymentHandler")
@RequiredArgsConstructor
public class CiDeploymentHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch deployments for a GitLab project.
     *
     * @param token       GitLab personal access token
     * @param baseUrl     GitLab instance base URL
     * @param project     project ID or URL-encoded path
     * @param environment environment filter (null = all)
     * @param since       fetch deployments updated after this timestamp
     * @param until       fetch deployments updated before this timestamp
     * @return list of deployment responses
     */
    public List<DeploymentResponse> fetchDeployments(String token, String baseUrl, String project,
                                                      String environment, Instant since, Instant until) {
        String encodedProject = URLEncoder.encode(project, StandardCharsets.UTF_8);
        List<DeploymentResponse> deployments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder(baseUrl)
                        .append("/api/v4/projects/").append(encodedProject)
                        .append("/deployments?per_page=").append(PAGE_SIZE)
                        .append("&order_by=updated_at&sort=desc")
                        .append("&page=").append(page);

                if (since != null) {
                    urlBuilder.append("&updated_after=").append(since.toString());
                }
                if (until != null) {
                    urlBuilder.append("&updated_before=").append(until.toString());
                }
                if (environment != null && !environment.isBlank()) {
                    urlBuilder.append("&environment=").append(
                            URLEncoder.encode(environment, StandardCharsets.UTF_8));
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode deploymentArray = jsonParser.parse(response);

                if (!deploymentArray.isArray() || deploymentArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode deploymentNode : deploymentArray) {
                    DeploymentResponse deployment = parseDeployment(deploymentNode);
                    if (deployment != null) {
                        deployments.add(deployment);
                    }
                }

                if (deploymentArray.size() < PAGE_SIZE) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch GitLab deployments page {} for project {}", page, project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} deployments for project {}", deployments.size(), project);
        return deployments;
    }

    private DeploymentResponse parseDeployment(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asLong());
            String env = jsonParser.getString(node, "environment");
            String status = jsonParser.getString(node, "status");
            String sha = jsonParser.getString(node, "sha");
            Instant createdAt = parseTimestamp(jsonParser.getString(node, "created_at"));
            Instant updatedAt = parseTimestamp(jsonParser.getString(node, "updated_at"));

            String triggeredBy = null;
            if (node.has("user") && !node.get("user").isNull()) {
                triggeredBy = jsonParser.getString(node.get("user"), "username");
            }

            String pipelineRunId = null;
            if (node.has("deployable") && !node.get("deployable").isNull()) {
                JsonNode deployable = node.get("deployable");
                if (deployable.has("pipeline") && !deployable.get("pipeline").isNull()) {
                    pipelineRunId = String.valueOf(deployable.get("pipeline").get("id").asLong());
                }
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("ref", jsonParser.getString(node, "ref"));
            if (node.has("iid")) {
                metadata.put("iid", node.get("iid").asInt());
            }

            return new DeploymentResponse(
                    externalId,
                    env,
                    status,
                    createdAt,
                    updatedAt,
                    sha,
                    null, // pipelineName
                    pipelineRunId,
                    triggeredBy,
                    metadata
            );
        } catch (Exception e) {
            log.warn("Failed to parse GitLab deployment node", e);
            return null;
        }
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
        headers.set("PRIVATE-TOKEN", token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
