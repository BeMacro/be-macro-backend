package com.bemacro.integration.azure.specification.application.handler;

import com.bemacro.integration.azure.specification.application.mapper.AzureBoardMapper;
import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
import com.bemacro.integration.azure.specification.domain.AzureBoardDTO;
import com.bemacro.integration.azure.specification.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Handler for Azure DevOps Board HTTP operations.
 * Uses {@link AzureBoardMapper} for JSON parsing.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BoardHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final AzureBoardMapper boardMapper;

    /**
     * Lists all boards for a project.
     */
    public List<AzureBoardDTO> listBoards(String pat, String organization, String project) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.BOARDS.toUrl(null, organization, project);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return boardMapper.mapBoardsListResponse(root);
        } catch (Exception e) {
            log.error("Failed to fetch boards for {}/{}", organization, project, e);
            return Collections.emptyList();
        }
    }

    /**
     * Gets board details including columns.
     */
    public AzureBoardDTO getBoard(String pat, String organization, String project, String boardId) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.BOARD.toUrl(null, organization, project, boardId);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return boardMapper.mapBoardDetail(root);
        } catch (Exception e) {
            log.error("Failed to fetch board details for boardId: {}", boardId, e);
            throw new IntegrationException(IntegrationErrorCode.API_REQUEST_FAILED, "Failed to fetch board details", e);
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
