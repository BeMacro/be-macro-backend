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
import java.util.List;

/**
 * Handles Jira Board operations.
 */
@Slf4j
@Component("jiraBoardHandler")
@RequiredArgsConstructor
public class BoardHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;

    public List<JiraBoard> listBoards(String url, String token) {
        List<JiraBoard> boards = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        String endpoint = JiraEndpoint.BOARDS.toUrl(url);

        try {
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("values");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    boards.add(new JiraBoard(
                            node.get("id").asLong(),
                            node.get("name").asText(),
                            node.get("type").asText()
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to list Jira boards", e);
        }
        return boards;
    }
    
    public record JiraBoard(Long id, String name, String type) {}
}
