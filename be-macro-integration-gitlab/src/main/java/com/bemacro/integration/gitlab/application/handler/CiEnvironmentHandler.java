package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Handler for fetching environments from GitLab CI API.
 * Uses /api/v4/projects/{id}/environments endpoint.
 */
@Slf4j
@Component("gitlabCiEnvironmentHandler")
@RequiredArgsConstructor
public class CiEnvironmentHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * List environments for a GitLab project.
     *
     * @param token   GitLab personal access token
     * @param baseUrl GitLab instance base URL
     * @param project project ID or URL-encoded path
     * @return list of environment responses
     */
    public List<EnvironmentResponse> listEnvironments(String token, String baseUrl, String project) {
        String encodedProject = URLEncoder.encode(project, StandardCharsets.UTF_8);
        List<EnvironmentResponse> environments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                String url = baseUrl + "/api/v4/projects/" + encodedProject
                        + "/environments?per_page=" + PAGE_SIZE + "&page=" + page;

                String response = httpClient.get(url, headers);
                JsonNode envArray = jsonParser.parse(response);

                if (!envArray.isArray() || envArray.isEmpty()) {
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
                log.error("Failed to fetch GitLab environments for project {}", project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} environments for project {}", environments.size(), project);
        return environments;
    }

    private EnvironmentResponse parseEnvironment(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asLong());
            String name = jsonParser.getString(node, "name");
            String tier = jsonParser.getString(node, "tier");
            String type = (tier != null && !tier.isBlank()) ? tier : "environment";
            return new EnvironmentResponse(externalId, name, type);
        } catch (Exception e) {
            log.warn("Failed to parse GitLab environment node", e);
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
