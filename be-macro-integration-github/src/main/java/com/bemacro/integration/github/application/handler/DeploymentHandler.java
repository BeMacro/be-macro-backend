package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching deployments from GitHub API.
 * Uses /repos/{owner}/{repo}/deployments and /repos/{owner}/{repo}/deployments/{id}/statuses endpoints.
 */
@Slf4j
@Component("githubDeploymentHandler")
@RequiredArgsConstructor
public class DeploymentHandler {

    private static final String API_BASE_URL = "https://api.github.com";
    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch deployments for a GitHub repository.
     *
     * @param token       GitHub personal access token
     * @param project     owner/repo format
     * @param environment environment filter (null = all)
     * @param since       fetch deployments after this timestamp
     * @param until       fetch deployments before this timestamp
     * @return list of deployment responses
     */
    public List<DeploymentResponse> fetchDeployments(String token, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'owner/repo'", project);
            return Collections.emptyList();
        }

        String owner = parts[0];
        String repo = parts[1];
        List<DeploymentResponse> deployments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder(API_BASE_URL)
                        .append("/repos/").append(owner).append("/").append(repo)
                        .append("/deployments?per_page=").append(PAGE_SIZE)
                        .append("&page=").append(page);

                if (environment != null && !environment.isBlank()) {
                    urlBuilder.append("&environment=").append(environment);
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode deploymentArray = jsonParser.parse(response);

                if (!deploymentArray.isArray() || deploymentArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode deploymentNode : deploymentArray) {
                    Instant createdAt = parseTimestamp(jsonParser.getString(deploymentNode, "created_at"));

                    // Filter by date range
                    if (since != null && createdAt != null && createdAt.isBefore(since)) {
                        hasMore = false;
                        break;
                    }
                    if (until != null && createdAt != null && createdAt.isAfter(until)) {
                        continue;
                    }

                    DeploymentResponse deployment = parseDeployment(deploymentNode, owner, repo, token, headers);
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
                log.error("Failed to fetch GitHub deployments page {} for {}", page, project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} deployments for {}", deployments.size(), project);
        return deployments;
    }

    private DeploymentResponse parseDeployment(JsonNode node, String owner, String repo,
                                                String token, HttpHeaders headers) {
        try {
            long deploymentId = node.get("id").asLong();
            String env = jsonParser.getString(node, "environment");
            String sha = jsonParser.getString(node, "sha");
            Instant createdAt = parseTimestamp(jsonParser.getString(node, "created_at"));
            Instant updatedAt = parseTimestamp(jsonParser.getString(node, "updated_at"));

            String triggeredBy = null;
            if (node.has("creator") && !node.get("creator").isNull()) {
                triggeredBy = jsonParser.getString(node.get("creator"), "login");
            }

            // Fetch the latest deployment status
            String status = fetchLatestDeploymentStatus(owner, repo, deploymentId, headers);

            String description = jsonParser.getString(node, "description");
            Map<String, Object> metadata = new HashMap<>();
            if (description != null) {
                metadata.put("description", description);
            }
            metadata.put("ref", jsonParser.getString(node, "ref"));
            metadata.put("task", jsonParser.getString(node, "task"));

            return new DeploymentResponse(
                    String.valueOf(deploymentId),
                    env,
                    status,
                    createdAt,
                    updatedAt,
                    sha,
                    null, // pipelineName - GitHub deployments don't have a pipeline name
                    null, // pipelineRunId
                    triggeredBy,
                    metadata
            );
        } catch (Exception e) {
            log.warn("Failed to parse deployment node", e);
            return null;
        }
    }

    private String fetchLatestDeploymentStatus(String owner, String repo, long deploymentId,
                                                HttpHeaders headers) {
        try {
            String url = API_BASE_URL + "/repos/" + owner + "/" + repo
                    + "/deployments/" + deploymentId + "/statuses?per_page=1";
            String response = httpClient.get(url, headers);
            JsonNode statusArray = jsonParser.parse(response);

            if (statusArray.isArray() && !statusArray.isEmpty()) {
                return jsonParser.getString(statusArray.get(0), "state");
            }
        } catch (Exception e) {
            log.warn("Failed to fetch deployment status for deployment {}", deploymentId, e);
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

    private HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
