package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.mapper.JiraProjectMapper;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Handler for Jira Project HTTP operations.
 * Uses {@link JiraProjectMapper} for JSON parsing.
 * Follows "First 100 + Search" pattern.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("jiraProjectHandler")
@RequiredArgsConstructor
public class ProjectHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;
    private final JiraProjectMapper projectMapper;

    private static final int DEFAULT_LIMIT = 100;

    /**
     * Lists projects with optional search query.
     * Follows "First 100 + Search" pattern.
     */
    public List<JiraProject> listProjects(String url, String token, String query) {
        HttpHeaders headers = connectionHandler.createHeaders(token);

        // Build URL with pagination and search params
        String baseUrl = JiraEndpoint.PROJECT_SEARCH.toUrl(url);
        StringBuilder endpoint = new StringBuilder(baseUrl)
                .append("?maxResults=").append(DEFAULT_LIMIT)
                .append("&orderBy=name");

        // Add search query if present
        if (StringUtils.isNotBlank(query)) {
            endpoint.append("&query=").append(query.trim());
        }

        try {
            String response = httpClient.get(endpoint.toString(), headers);
            JsonNode root = jsonParser.parse(response);
            return projectMapper.mapProjectsResponse(root);
        } catch (Exception e) {
            log.error("Failed to list Jira projects with query: {}", query, e);
            return Collections.emptyList();
        }
    }

    public record JiraProject(String id, String key, String name, String type) {}
}
