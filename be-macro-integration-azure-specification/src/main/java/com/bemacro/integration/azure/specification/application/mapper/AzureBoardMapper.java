package com.bemacro.integration.azure.specification.application.mapper;

import com.bemacro.integration.azure.specification.domain.AzureBoardColumnDTO;
import com.bemacro.integration.azure.specification.domain.AzureBoardDTO;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps Azure DevOps Board JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AzureBoardMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Maps boards list response to list of AzureBoardDTO.
     */
    public List<AzureBoardDTO> mapBoardsListResponse(JsonNode root) {
        List<AzureBoardDTO> boards = new ArrayList<>();
        JsonNode values = root.get("value");
        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                boards.add(mapBoardSummary(node));
            }
        }
        return boards;
    }

    /**
     * Maps a board summary (from list endpoint).
     */
    public AzureBoardDTO mapBoardSummary(JsonNode node) {
        return AzureBoardDTO.builder()
                .id(jsonParser.getString(node, "id"))
                .name(jsonParser.getString(node, "name"))
                .build();
    }

    /**
     * Maps detailed board response (includes columns).
     */
    public AzureBoardDTO mapBoardDetail(JsonNode root) {
        List<AzureBoardColumnDTO> columns = mapColumns(root.get("columns"));

        return AzureBoardDTO.builder()
                .id(jsonParser.getString(root, "id"))
                .name(jsonParser.getString(root, "name"))
                .columns(columns)
                .build();
    }

    /**
     * Maps columns array to list of AzureBoardColumnDTO.
     */
    public List<AzureBoardColumnDTO> mapColumns(JsonNode columnsNode) {
        List<AzureBoardColumnDTO> columns = new ArrayList<>();
        if (columnsNode == null || !columnsNode.isArray()) {
            return columns;
        }

        for (JsonNode col : columnsNode) {
            columns.add(mapColumn(col));
        }
        return columns;
    }

    /**
     * Maps a single column JSON node to DTO.
     */
    public AzureBoardColumnDTO mapColumn(JsonNode col) {
        Map<String, String> mappings = extractStateMappings(col.get("stateMappings"));

        return AzureBoardColumnDTO.builder()
                .id(jsonParser.getString(col, "id"))
                .name(jsonParser.getString(col, "name"))
                .columnType(jsonParser.getString(col, "columnType", null))
                .isSplit(jsonParser.getBoolean(col, "isSplit"))
                .itemLimit(jsonParser.getInt(col, "itemLimit", 0))
                .stateMappings(mappings)
                .build();
    }

    /**
     * Extracts state mappings from JSON node.
     */
    private Map<String, String> extractStateMappings(JsonNode stateMappings) {
        Map<String, String> mappings = new HashMap<>();
        if (stateMappings != null && stateMappings.isObject()) {
            stateMappings.fields().forEachRemaining(entry ->
                    mappings.put(entry.getKey(), entry.getValue().asText()));
        }
        return mappings;
    }
}
