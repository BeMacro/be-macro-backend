package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.scm.WorkItemPayload;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.mapper.JiraIssueMapper;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Handler for Jira Issue HTTP operations.
 * Uses {@link JiraIssueMapper} for JSON parsing.
 * Updated to use /rest/api/3/search/jql (GET) as per Jira API migration.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IssueHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;
    private final JiraIssueMapper issueMapper;

    private static final DateTimeFormatter JIRA_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("UTC"));

    /**
     * Searches issues using JQL query.
     * Uses GET /rest/api/3/search/jql endpoint.
     */
    public List<JiraIssue> searchIssues(String url, String token, String jql) {
        HttpHeaders headers = connectionHandler.createHeaders(token);

        String endpoint = buildSearchUrl(url, jql, 100,
                "summary,status,issuetype,assignee,priority,created,updated", null);

        try {
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            return issueMapper.mapSearchResponse(root);
        } catch (Exception e) {
            log.error("Failed to search Jira issues with JQL: {}", jql, e);
            return List.of();
        }
    }

    /**
     * Fetches raw issues for sync with changelog expanded - single project.
     * Uses GET /rest/api/3/search/jql endpoint.
     */
    public List<WorkItemPayload> fetchRawIssues(String url, String token, String projectKey, Instant since) {
        return fetchRawIssuesWithJql(url, token, "project = '" + projectKey + "'", since);
    }

    /**
     * Fetches raw issues for sync with changelog expanded - multi-project.
     * Uses JQL `project in ('A', 'B', 'C')` for efficient single query.
     */
    public List<WorkItemPayload> fetchRawIssuesMultiProject(String url, String token, List<String> projectKeys, Instant since) {
        if (projectKeys == null || projectKeys.isEmpty()) {
            return List.of();
        }

        // Build JQL: project in ('PROJ1', 'PROJ2', 'PROJ3')
        String projectsJql = projectKeys.stream()
                .map(pk -> "'" + pk + "'")
                .collect(java.util.stream.Collectors.joining(", ", "project in (", ")"));

        return fetchRawIssuesWithJql(url, token, projectsJql, since);
    }

    /**
     * Internal method to fetch issues with a given JQL project filter.
     */
    private List<WorkItemPayload> fetchRawIssuesWithJql(String url, String token, String projectJql, Instant since) {
        HttpHeaders headers = connectionHandler.createHeaders(token);

        StringBuilder jql = new StringBuilder(projectJql);
        if (since != null) {
            jql.append(" AND updated >= '").append(JIRA_DATE_FORMATTER.format(since)).append("'");
        }

        String endpoint = buildSearchUrl(url, jql.toString(), 100, "*all", "changelog");

        try {
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            return issueMapper.mapToWorkItemPayloads(root);
        } catch (Exception e) {
            log.error("Failed to fetch raw Jira issues with JQL: {}", jql, e);
            throw new IntegrationException(IntegrationErrorCode.SYNC_FAILED, "Sync failed with JQL: " + jql, e);
        }
    }

    /**
     * Builds the search URL with query parameters for GET /rest/api/3/search/jql
     */
    private String buildSearchUrl(String baseUrl, String jql, int maxResults, String fields, String expand) {
        StringBuilder urlBuilder = new StringBuilder(JiraEndpoint.SEARCH.toUrl(baseUrl));
        urlBuilder.append("?jql=").append(URLEncoder.encode(jql, StandardCharsets.UTF_8));
        urlBuilder.append("&maxResults=").append(maxResults);

        if (fields != null && !fields.isBlank()) {
            urlBuilder.append("&fields=").append(URLEncoder.encode(fields, StandardCharsets.UTF_8));
        }

        if (expand != null && !expand.isBlank()) {
            urlBuilder.append("&expand=").append(URLEncoder.encode(expand, StandardCharsets.UTF_8));
        }

        return urlBuilder.toString();
    }

    public record JiraIssue(Long id, String key, String summary, Map<String, Object> fields) {}
}
