package com.bemacro.integration.azure.specification.application.handler;

import com.bemacro.integration.azure.specification.application.mapper.AzureWorkItemMapper;
import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
import com.bemacro.integration.azure.specification.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.azure.specification.domain.AzureWorkItemDTO;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Handler for Azure DevOps Work Item HTTP operations.
 * Uses {@link AzureWorkItemMapper} for JSON parsing.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkItemHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final AzureWorkItemMapper workItemMapper;

    /**
     * Executes WIQL query and fetches work items.
     */
    public List<AzureWorkItemDTO> queryWorkItems(String pat, String organization, String project, String query) {
        HttpHeaders headers = createHeaders(pat);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String url = AzureDevOpsEndpoint.WIQL.toUrl(null, organization, project);
        Map<String, String> body = Map.of("query", query);

        try {
            String response = httpClient.post(url, body, headers);
            JsonNode root = jsonParser.parse(response);
            List<Integer> ids = workItemMapper.extractWorkItemIds(root);

            if (ids.isEmpty()) {
                return Collections.emptyList();
            }
            return getWorkItemsBatch(pat, organization, project, ids);
        } catch (Exception e) {
            log.error("Failed to execute WIQL query for {}/{}", organization, project, e);
            throw new IntegrationException(IntegrationErrorCode.API_REQUEST_FAILED, "Failed to execute WIQL query", e);
        }
    }

    /**
     * Fetches work items by IDs in batch.
     */
    public List<AzureWorkItemDTO> getWorkItemsBatch(String pat, String organization, String project, List<Integer> ids) {
        if (ids.isEmpty()) return Collections.emptyList();

        HttpHeaders headers = createHeaders(pat);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String url = AzureDevOpsEndpoint.WORK_ITEMS_BATCH.toUrl(null, organization, project);
        Map<String, Object> body = Map.of(
                "ids", ids,
                "fields", List.of(
                        "System.Id", "System.Title", "System.State", "System.WorkItemType",
                        "System.AssignedTo", "Microsoft.VSTS.Common.Priority",
                        "System.IterationPath", "System.AreaPath", "System.CreatedDate", "System.ChangedDate"));

        try {
            String response = httpClient.post(url, body, headers);
            JsonNode root = jsonParser.parse(response);
            return workItemMapper.mapBatchResponse(root);
        } catch (Exception e) {
            log.error("Failed to fetch work items batch for {}/{}", organization, project, e);
            throw new IntegrationException(IntegrationErrorCode.API_REQUEST_FAILED, "Failed to fetch work items batch", e);
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
