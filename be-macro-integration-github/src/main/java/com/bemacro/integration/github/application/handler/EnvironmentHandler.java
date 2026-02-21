package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching environments from GitHub API.
 * Uses /repos/{owner}/{repo}/environments endpoint.
 */
@Slf4j
@Component("githubEnvironmentHandler")
@RequiredArgsConstructor
public class EnvironmentHandler {

    private static final String API_BASE_URL = "https://api.github.com";
    private static final int PAGE_SIZE = 30;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * List environments for a GitHub repository.
     *
     * @param token   GitHub personal access token
     * @param project owner/repo format
     * @return list of environment responses
     */
    public List<EnvironmentResponse> listEnvironments(String token, String project) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'owner/repo'", project);
            return Collections.emptyList();
        }

        String owner = parts[0];
        String repo = parts[1];
        List<EnvironmentResponse> environments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                String url = API_BASE_URL + "/repos/" + owner + "/" + repo
                        + "/environments?per_page=" + PAGE_SIZE + "&page=" + page;

                String response = httpClient.get(url, headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode envArray = responseNode.get("environments");

                if (envArray == null || !envArray.isArray() || envArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode envNode : envArray) {
                    EnvironmentResponse env = parseEnvironment(envNode);
                    if (env != null) {
                        environments.add(env);
                    }
                }

                if (envArray.size() < PAGE_SIZE) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch GitHub environments for {}", project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} environments for {}", environments.size(), project);
        return environments;
    }

    private EnvironmentResponse parseEnvironment(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asLong());
            String name = jsonParser.getString(node, "name");
            return new EnvironmentResponse(externalId, name, "environment");
        } catch (Exception e) {
            log.warn("Failed to parse environment node", e);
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

    private HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
