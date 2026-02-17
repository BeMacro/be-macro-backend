package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles Jira Sprint operations.
 */
@Slf4j
@Component("jiraSprintHandler")
@RequiredArgsConstructor
public class SprintHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;

    public List<JiraSprint> listSprints(String url, String token, Long boardId) {
        List<JiraSprint> sprints = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        String endpoint = JiraEndpoint.BOARD_SPRINTS.toUrl(url).replace("{boardId}", String.valueOf(boardId));

        try {
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("values");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    sprints.add(new JiraSprint(
                            node.get("id").asLong(),
                            node.get("name").asText(),
                            node.get("state").asText(),
                            jsonParser.getString(node, "startDate"),
                            jsonParser.getString(node, "endDate")
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to list Jira sprints for board {}", boardId, e);
        }
        return sprints;
    }
    
    public record JiraSprint(Long id, String name, String state, String startDate, String endDate) {}
}
