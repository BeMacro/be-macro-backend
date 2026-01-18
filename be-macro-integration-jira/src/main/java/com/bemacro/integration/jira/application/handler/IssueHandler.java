package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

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
    
    public record JiraIssue(Long id, String key, String summary, Map<String, Object> fields) {}
}
