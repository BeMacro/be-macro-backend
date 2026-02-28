package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.mapper.JiraBoardMapper;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for Jira Board HTTP operations.
 * Uses {@link JiraBoardMapper} for JSON parsing.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("jiraBoardHandler")
@RequiredArgsConstructor
public class BoardHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final ConnectionHandler connectionHandler;
    private final JiraBoardMapper boardMapper;

    private static final int DEFAULT_LIMIT = 100;

    /**
     * Lists boards with optional search query.
     */
    public List<JiraBoard> listBoards(String url, String token, String query) {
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
            return boardMapper.mapBoardsResponse(root);
        } catch (Exception e) {
            log.error("Failed to list Jira boards", e);
            return Collections.emptyList();
        }
    }

    /**
     * Gets board configuration including statuses.
     */
    public JiraBoardConfig getBoardConfiguration(String url, String token, Long boardId) {
        HttpHeaders headers = connectionHandler.createHeaders(token);
        String endpoint = JiraEndpoint.BOARD_CONFIGURATION.toUrl(url).replace("{boardId}", String.valueOf(boardId));

        try {
            // First fetch the status map to resolve IDs to names
            Map<String, String> statusMap = getStatusesMap(url, headers);

            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            return boardMapper.mapBoardConfiguration(root, boardId, statusMap);
        } catch (Exception e) {
            log.error("Failed to get board configuration for boardId: {}", boardId, e);
            throw new IntegrationException(IntegrationErrorCode.API_REQUEST_FAILED, "Failed to get board configuration",
                    e);
        }
    }

    /**
     * Fetches all statuses to map from status ID to name.
     */
    private Map<String, String> getStatusesMap(String url, HttpHeaders headers) {
        String statusesEndpoint = JiraEndpoint.STATUSES.toUrl(url);
        Map<String, String> statusMap = new HashMap<>();
        try {
            String response = httpClient.get(statusesEndpoint, headers);
            JsonNode root = jsonParser.parse(response);
            if (root.isArray()) {
                for (JsonNode statusNode : root) {
                    String id = jsonParser.getString(statusNode, "id");
                    String name = jsonParser.getString(statusNode, "name");
                    if (id != null && name != null) {
                        statusMap.put(id, name);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to get statuses map, falling back to raw IDs: {}", e.getMessage());
        }
        return statusMap;
    }

    public record JiraBoard(Long id, String name, String type) {
    }

    public record JiraBoardConfig(Long boardId, List<String> statuses) {
    }
}
