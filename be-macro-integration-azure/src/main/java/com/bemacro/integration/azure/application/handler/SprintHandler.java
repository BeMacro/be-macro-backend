package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.azure.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.azure.domain.AzureIterationDTO;
import com.bemacro.integration.azure.domain.AzureWorkItemDTO;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Handles Azure Sprints (Iterations) operations.
 */
@Slf4j
@Component("azureSprintHandler")
@RequiredArgsConstructor
public class SprintHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final WorkItemHandler workItemHandler;

    /**
     * Lists iterations (sprints) for a team/project.
     */
    public List<AzureIterationDTO> listIterations(String pat, String organization, String project) {
        List<AzureIterationDTO> iterations = new ArrayList<>();
        HttpHeaders headers = createHeaders(pat);

        // Note: This endpoint gets iterations for the default team.
        // Fuller implementation might require specifying team.
        String url = AzureDevOpsEndpoint.ITERATIONS.toUrl(null, organization, project, "");

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("value");

            if (values != null && values.isArray()) {
                for (JsonNode node : values) {
                    AzureIterationDTO.AzureIterationAttributes attrs = null;
                    if (node.has("attributes")) {
                        JsonNode attrNode = node.get("attributes");
                        attrs = AzureIterationDTO.AzureIterationAttributes.builder()
                                .startDate(parseDate(attrNode.get("startDate")))
                                .finishDate(parseDate(attrNode.get("finishDate")))
                                .timeFrame(attrNode.has("timeFrame") ? attrNode.get("timeFrame").asText() : null)
                                .build();
                    }

                    iterations.add(AzureIterationDTO.builder()
                            .id(node.get("id").asText())
                            .name(node.get("name").asText())
                            .path(node.get("path").asText())
                            .url(node.get("url").asText())
                            .attributes(attrs)
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch iterations for {}/{}", organization, project, e);
        }

        return iterations;
    }

    /**
     * Gets work items for a specific iteration (sprint).
     */
    public List<AzureWorkItemDTO> getIterationWorkItems(String pat, String organization, String project,
            String iterationId) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.ITERATION_WORK_ITEMS.toUrl(null)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{iterationId}", iterationId);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode relations = root.get("workItemRelations");

            List<Integer> ids = new ArrayList<>();
            if (relations != null && relations.isArray()) {
                for (JsonNode rel : relations) {
                    JsonNode target = rel.get("target");
                    if (target != null && target.has("id")) {
                        ids.add(target.get("id").asInt());
                    }
                }
            }

            if (ids.isEmpty()) {
                return new ArrayList<>();
            }

            return workItemHandler.getWorkItemsBatch(pat, organization, project, ids);

        } catch (Exception e) {
            log.error("Failed to fetch work items for iteration {} in {}/{}", iterationId, organization, project, e);
            throw new RuntimeException("Failed to fetch iteration work items", e);
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }

    private Instant parseDate(JsonNode dateNode) {
        if (dateNode == null || dateNode.isNull())
            return null;
        try {
            return Instant.parse(dateNode.asText());
        } catch (Exception e) {
            log.warn("Failed to parse date: {}", dateNode.asText());
            return null;
        }
    }
}
