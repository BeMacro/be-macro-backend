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
import java.util.List;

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
            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            return boardMapper.mapBoardConfiguration(root, boardId);
        } catch (Exception e) {
            log.error("Failed to get board configuration for boardId: {}", boardId, e);
            throw new IntegrationException(IntegrationErrorCode.API_REQUEST_FAILED, "Failed to get board configuration", e);
        }
    }

    public record JiraBoard(Long id, String name, String type) {}
    public record JiraBoardConfig(Long boardId, List<String> statuses) {}
}
