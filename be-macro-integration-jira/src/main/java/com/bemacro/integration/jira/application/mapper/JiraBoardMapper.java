package com.bemacro.integration.jira.application.mapper;

import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.handler.BoardHandler.JiraBoard;
import com.bemacro.integration.jira.application.handler.BoardHandler.JiraBoardConfig;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps Jira Board JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JiraBoardMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Maps boards list response to list of JiraBoard.
     */
    public List<JiraBoard> mapBoardsResponse(JsonNode root) {
        List<JiraBoard> boards = new ArrayList<>();
        JsonNode values = root.get("values");

        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                boards.add(mapBoard(node));
            }
        }
        return boards;
    }

    /**
     * Maps a single board JSON node to DTO.
     */
    public JiraBoard mapBoard(JsonNode node) {
        return new JiraBoard(
                node.get("id").asLong(),
                jsonParser.getString(node, "name"),
                jsonParser.getString(node, "type"));
    }

    /**
     * Maps board configuration response to JiraBoardConfig.
     */
    public JiraBoardConfig mapBoardConfiguration(JsonNode root, Long boardId, java.util.Map<String, String> statusMap) {
        List<String> statuses = extractStatuses(root.get("columnConfig"), statusMap);
        return new JiraBoardConfig(boardId, statuses);
    }

    /**
     * Extracts status IDs from column configuration and maps to names.
     */
    private List<String> extractStatuses(JsonNode columnConfig, java.util.Map<String, String> statusMap) {
        List<String> statuses = new ArrayList<>();

        if (columnConfig == null || !columnConfig.has("columns")) {
            return statuses;
        }

        for (JsonNode column : columnConfig.get("columns")) {
            if (column.has("statuses")) {
                for (JsonNode status : column.get("statuses")) {
                    String statusId = jsonParser.getString(status, "id");
                    if (statusId != null && !statusId.isBlank()) {
                        String statusName = statusMap.getOrDefault(statusId, statusId);
                        statuses.add(statusName);
                    }
                }
            }
        }
        return statuses;
    }
}
