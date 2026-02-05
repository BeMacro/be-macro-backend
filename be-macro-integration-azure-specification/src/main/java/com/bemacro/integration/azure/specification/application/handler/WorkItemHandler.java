package com.bemacro.integration.azure.specification.application.handler;

import com.bemacro.integration.azure.specification.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.azure.specification.domain.AzureWorkItemDTO;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkItemHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<AzureWorkItemDTO> queryWorkItems(String pat, String organization, String project, String query) {
        HttpHeaders headers = createHeaders(pat);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String url = AzureDevOpsEndpoint.WIQL.toUrl(null, organization, project);
        Map<String, String> body = Map.of("query", query);
        try {
            String response = httpClient.post(url, body, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode workItems = root.get("workItems");
            List<Integer> ids = new ArrayList<>();
            if (workItems != null && workItems.isArray()) {
                for (JsonNode node : workItems) {
                    ids.add(node.get("id").asInt());
                }
            }
            if (ids.isEmpty()) {
                return Collections.emptyList();
            }
            return getWorkItemsBatch(pat, organization, project, ids);
        } catch (Exception e) {
            log.error("Failed to execute WIQL query for {}/{}", organization, project, e);
            throw new RuntimeException("Failed to execute WIQL query", e);
        }
    }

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
            JsonNode values = root.get("value");
            List<AzureWorkItemDTO> result = new ArrayList<>();
            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    Map<String, Object> fields = new HashMap<>();
                    JsonNode fieldsNode = node.get("fields");
                    if (fieldsNode != null) {
                        fieldsNode.fields().forEachRemaining(entry -> {
                            if (entry.getValue().isObject()) {
                                Map<String, Object> complex = new HashMap<>();
                                entry.getValue().fields()
                                        .forEachRemaining(f -> complex.put(f.getKey(), f.getValue().asText()));
                                fields.put(entry.getKey(), complex);
                            } else {
                                fields.put(entry.getKey(), entry.getValue().asText());
                            }
                        });
                    }
                    result.add(AzureWorkItemDTO.builder()
                            .id(node.get("id").asInt())
                            .rev(node.get("rev").asInt())
                            .url(node.get("url").asText())
                            .fields(fields)
                            .build());
                }
            }
            return result;
        } catch (Exception e) {
            log.error("Failed to fetch work items batch for {}/{}", organization, project, e);
            throw new RuntimeException("Failed to fetch work items batch", e);
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
