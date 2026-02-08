package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles Jira Project operations using the "Initial 100 + Search" pattern.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;

    private static final int DEFAULT_LIMIT = 100;

    public List<JiraProject> listProjects(String url, String token, String query) {
        List<JiraProject> projects = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        
        // Build URL with pagination and search params
        String baseUrl = JiraEndpoint.PROJECT_SEARCH.toUrl(url);
        StringBuilder endpoint = new StringBuilder(baseUrl)
                .append("?maxResults=").append(DEFAULT_LIMIT)
                .append("&orderBy=name"); // Ensure alphabetical order
        
        // Add search query if present
        if (StringUtils.isNotBlank(query)) {
            endpoint.append("&query=").append(query.trim());
        }

        try {
            String response = httpClient.get(endpoint.toString(), headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("values");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    projects.add(new JiraProject(
                            node.get("id").asText(),
                            node.get("key").asText(),
                            node.get("name").asText(),
                            jsonParser.getString(node, "projectTypeKey")
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to list Jira projects with query: {}", query, e);
            // In case of error (e.g., API not supported), return empty or handle gracefully
        }
        return projects;
    }
    
    public record JiraProject(String id, String key, String name, String type) {}
}
