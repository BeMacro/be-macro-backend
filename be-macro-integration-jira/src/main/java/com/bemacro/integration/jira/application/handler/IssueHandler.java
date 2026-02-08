package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import com.bemacro.integration.core.model.scm.WorkItemPayload;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles Jira Issue operations.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IssueHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;
    
    private static final DateTimeFormatter JIRA_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("UTC"));

    public List<JiraIssue> searchIssues(String url, String token, String jql) {
        List<JiraIssue> issues = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        
        // Use POST search to support larger JQL strings
        String endpoint = JiraEndpoint.SEARCH.toUrl(url);
        Map<String, Object> body = Map.of(
                "jql", jql,
                "maxResults", 100, // Chunking needed for production
                "fields", List.of("summary", "status", "issuetype", "assignee", "priority", "created", "updated")
        );

        try {
            // Updated IntegrationHttpClient supports POST with custom headers now
            String response = httpClient.post(endpoint, body, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("issues");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    JsonNode fields = node.get("fields");
                    Map<String, Object> fieldMap = new HashMap<>();
                    if (fields != null) {
                        fields.fields().forEachRemaining(entry -> fieldMap.put(entry.getKey(), entry.getValue()));
                    }
                    
                    issues.add(new JiraIssue(
                            node.get("id").asLong(),
                            node.get("key").asText(),
                            jsonParser.getString(fields, "summary"),
                            fieldMap
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to search Jira issues with JQL: {}", jql, e);
        }
        return issues;
    }

    public List<WorkItemPayload> fetchRawIssues(String url, String token, String projectKey, Instant since) {
        List<WorkItemPayload> rawItems = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        
        StringBuilder jql = new StringBuilder("project = '").append(projectKey).append("'");
        if (since != null) {
            jql.append(" AND updated >= '").append(JIRA_DATE_FORMATTER.format(since)).append("'");
        }
        
        String endpoint = JiraEndpoint.SEARCH.toUrl(url);
        Map<String, Object> body = Map.of(
                "jql", jql.toString(),
                "maxResults", 100, // TODO: Pagination
                "expand", List.of("changelog"), // CRITICAL: Fetch history
                "fields", List.of("*all")
        );

        try {
            String response = httpClient.post(endpoint, body, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("issues");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    String id = node.get("id").asText();
                    String key = node.get("key").asText();
                    
                    // Extract updated date for sync logic
                    Instant updated = Instant.now();
                    if (node.has("fields") && node.get("fields").has("updated")) {
                        String updatedStr = node.get("fields").get("updated").asText();
                        updated = Instant.parse(updatedStr); // Jira uses ISO-8601
                    }

                    rawItems.add(new WorkItemPayload(
                            id,
                            key,
                            updated,
                            node.toString() // Store RAW JSON payload
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch raw Jira issues for project: {}", projectKey, e);
            throw new RuntimeException("Sync failed for project: " + projectKey, e);
        }
        return rawItems;
    }
    
    public record JiraIssue(Long id, String key, String summary, Map<String, Object> fields) {}
}
