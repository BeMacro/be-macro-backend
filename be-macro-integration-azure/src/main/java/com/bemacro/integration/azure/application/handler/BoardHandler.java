package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.azure.domain.AzureBoardColumnDTO;
import com.bemacro.integration.azure.domain.AzureBoardDTO;
import com.bemacro.integration.azure.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Handles Azure Boards operations.
 */
@Slf4j
@Component("azureBoardHandler")
@RequiredArgsConstructor
public class BoardHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Lists boards for a project.
     */
    public List<AzureBoardDTO> listBoards(String pat, String organization, String project) {
        List<AzureBoardDTO> boards = new ArrayList<>();
        HttpHeaders headers = createHeaders(pat);

        String url = AzureDevOpsEndpoint.BOARDS.toUrl(null, organization, project, "");

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("value");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    boards.add(AzureBoardDTO.builder()
                            .id(node.get("id").asText())
                            .name(node.get("name").asText())
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch boards for {}/{}", organization, project, e);
        }

        return boards;
    }

    /**
     * Gets board details including columns.
     */
    public AzureBoardDTO getBoard(String pat, String organization, String project, String boardId) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.BOARD.toUrl(null)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{boardId}", boardId);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);

            List<AzureBoardColumnDTO> columns = new ArrayList<>();
            JsonNode columnsNode = root.get("columns");
            if (columnsNode != null && columnsNode.isArray()) {
                for (JsonNode col : columnsNode) {
                    Map<String, String> mappings = new HashMap<>();
                    JsonNode stateMappings = col.get("stateMappings");
                    if (stateMappings != null && stateMappings.isObject()) {
                        stateMappings.fields()
                                .forEachRemaining(entry -> mappings.put(entry.getKey(), entry.getValue().asText()));
                    }

                    columns.add(AzureBoardColumnDTO.builder()
                            .id(col.get("id").asText())
                            .name(col.get("name").asText())
                            .columnType(col.has("columnType") ? col.get("columnType").asText() : null)
                            .isSplit(col.has("isSplit") && col.get("isSplit").asBoolean())
                            .itemLimit(col.has("itemLimit") ? col.get("itemLimit").asInt() : 0)
                            .stateMappings(mappings)
                            .build());
                }
            }

            return AzureBoardDTO.builder()
                    .id(root.get("id").asText())
                    .name(root.get("name").asText())
                    .columns(columns)
                    .build();

        } catch (Exception e) {
            log.error("Failed to fetch board details for boardId: {}", boardId, e);
            throw new RuntimeException("Failed to fetch board details", e);
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
