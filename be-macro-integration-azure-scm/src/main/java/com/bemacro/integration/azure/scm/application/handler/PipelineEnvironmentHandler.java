package com.bemacro.integration.azure.scm.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching pipeline environments from Azure DevOps API.
 * Uses https://dev.azure.com/{org}/{project}/_apis/pipelines/environments endpoint.
 */
@Slf4j
@Component("azurePipelineEnvironmentHandler")
@RequiredArgsConstructor
public class PipelineEnvironmentHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * List pipeline environments from Azure DevOps.
     *
     * @param token   Azure DevOps PAT
     * @param project org/project format
     * @return list of environment responses
     */
    public List<EnvironmentResponse> listEnvironments(String token, String project) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'org/project'", project);
            return Collections.emptyList();
        }

        String org = parts[0];
        String projectName = parts[1];
        List<EnvironmentResponse> environments = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int top = PAGE_SIZE;
        int continuationToken = 0;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder("https://dev.azure.com/")
                        .append(org).append("/").append(projectName)
                        .append("/_apis/pipelines/environments?api-version=7.0")
                        .append("&$top=").append(top);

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

                for (JsonNode envNode : valuesNode) {
                    EnvironmentResponse env = parseEnvironment(envNode);
                    if (env != null) {
                        environments.add(env);
                    }
                }

                if (valuesNode.size() < top) {
                    hasMore = false;
                } else {
                    continuationToken += top;
                }

            } catch (Exception e) {
                log.error("Failed to fetch Azure Pipelines environments for {}", project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} environments for {}", environments.size(), project);
        return environments;
    }

    private EnvironmentResponse parseEnvironment(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asInt());
            String name = jsonParser.getString(node, "name");
            return new EnvironmentResponse(externalId, name, "environment");
        } catch (Exception e) {
            log.warn("Failed to parse Azure environment node", e);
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

    private HttpHeaders createAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
