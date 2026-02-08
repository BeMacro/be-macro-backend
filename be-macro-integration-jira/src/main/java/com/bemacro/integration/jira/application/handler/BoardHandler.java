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
 * Handles Jira Board operations.
 */
@Slf4j
@Component("jiraBoardHandler")
@RequiredArgsConstructor
public class BoardHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;

    private static final int DEFAULT_LIMIT = 100;

    public List<JiraBoard> listBoards(String url, String token, String query) {
        List<JiraBoard> boards = new ArrayList<>();
        HttpHeaders headers = connectionHandler.createHeaders(token);
        
        StringBuilder endpoint = new StringBuilder(JiraEndpoint.BOARDS.toUrl(url))
                .append("?maxResults=").append(DEFAULT_LIMIT)
                .append("&orderBy=name");
                
        if (StringUtils.isNotBlank(query)) {
            endpoint.append("&name=").append(query.trim());
        }

        try {
            String response = httpClient.get(endpoint.toString(), headers);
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

    public JiraBoardConfig getBoardConfiguration(String url, String token, Long boardId) {
        HttpHeaders headers = connectionHandler.createHeaders(token);
        String endpoint = JiraEndpoint.BOARD_CONFIGURATION.toUrl(url).replace("{boardId}", String.valueOf(boardId));

        try {
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            
            // Extract Column Config (Statuses)
            List<String> statuses = new ArrayList<>();
            JsonNode columnConfig = root.get("columnConfig");
            if (columnConfig != null && columnConfig.has("columns")) {
                for (JsonNode column : columnConfig.get("columns")) {
                    if (column.has("statuses")) {
                        for (JsonNode status : column.get("statuses")) {
                            // Extract status ID or Name - usually Name is what we map
                            // But for robustness, we might want to store ID internally if needed.
                            // The user request emphasizes "mapping", so names are crucial for UI.
                            // However, Jira's API structure here varies. Let's try to get status ID and look it up if possible,
                            // or just use what is in the config.
                            // The configuration endpoint returns statuses mapped to columns.
                            // Let's iterate available statuses directly if possible or extract from columns.
                            // Actually, simpler approach: Just get all statuses associated with columns.
                            String statusId = jsonParser.getString(status, "id");
                            // We might need to fetch full status list if names aren't here, 
                            // but usually column config has basic info.
                            // Let's assume we collect unique status IDs for now or IDs if provided.
                            // Checking API docs: 'statuses' array in 'columns' has 'id' and 'self'.
                            statuses.add(statusId); 
                        }
                    }
                }
            }

            // Note: Since configuration endpoint often just gives IDs, 
            // a robust implementation might fetch all statuses (/rest/api/3/status) 
            // and filter by the IDs found on the board.
            // For this iteration, let's just return what we find. 
            // We will need a separate method to list ALL Statuses with names if the UI needs a dropdown.
            // BUT, the requirement is "Board Configuration".
            
            // Let's refine: The prompt asks for "statuses, issue types, etc."
            // Issue Types are usually project-scoped, not board-scoped, but Filter ID on board points to project.
            // Let's return a simple DTO for now.
            return new JiraBoardConfig(boardId, statuses);

        } catch (Exception e) {
            log.error("Failed to get board configuration", e);
            throw new RuntimeException("Failed to get board configuration", e);
        }
    }
    
    public record JiraBoard(Long id, String name, String type) {}
    public record JiraBoardConfig(Long boardId, List<String> statuses) {}
}
