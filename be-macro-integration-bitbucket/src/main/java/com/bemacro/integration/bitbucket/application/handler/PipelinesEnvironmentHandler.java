package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching deployment environments from Bitbucket API.
 * Uses /2.0/repositories/{workspace}/{repo_slug}/environments endpoint.
 */
@Slf4j
@Component("bitbucketPipelinesEnvironmentHandler")
@RequiredArgsConstructor
public class PipelinesEnvironmentHandler {

    private static final String API_BASE_URL = "https://api.bitbucket.org";
    private static final int PAGE_SIZE = 50;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * List deployment environments for a Bitbucket repository.
     *
     * @param token   Bitbucket access token
     * @param project workspace/repo_slug format
     * @return list of environment responses
     */
    public List<EnvironmentResponse> listEnvironments(String token, String project) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'workspace/repo_slug'", project);
            return Collections.emptyList();
        }

        String workspace = parts[0];
        String repoSlug = parts[1];
        List<EnvironmentResponse> environments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String nextUrl = API_BASE_URL + "/2.0/repositories/" + workspace + "/" + repoSlug
                + "/environments?pagelen=" + PAGE_SIZE;

        while (nextUrl != null) {
            try {
                String response = httpClient.get(nextUrl, headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode valuesNode = responseNode.get("values");

                if (valuesNode == null || !valuesNode.isArray()) {
                    break;
                }

                for (JsonNode envNode : valuesNode) {
                    EnvironmentResponse env = parseEnvironment(envNode);
                    if (env != null) {
                        environments.add(env);
                    }
                }

                // Get next page
                if (responseNode.has("next") && !responseNode.get("next").isNull()) {
                    nextUrl = responseNode.get("next").asText();
                } else {
                    nextUrl = null;
                }

            } catch (Exception e) {
                log.error("Failed to fetch Bitbucket environments for {}", project, e);
                nextUrl = null;
            }
        }

        log.info("Fetched {} environments for {}", environments.size(), project);
        return environments;
    }

    private EnvironmentResponse parseEnvironment(JsonNode node) {
        try {
            String externalId = jsonParser.getString(node, "uuid");
            if (externalId != null) {
                externalId = externalId.replace("{", "").replace("}", "");
            }
            String name = jsonParser.getString(node, "name");
            String type = jsonParser.getString(node, "environment_type");
            if (type == null || type.isBlank()) {
                type = "environment";
            }
            return new EnvironmentResponse(externalId, name, type);
        } catch (Exception e) {
            log.warn("Failed to parse Bitbucket environment node", e);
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
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
