package com.bemacro.integration.jira.application.mapper;

import com.bemacro.integration.core.presentation.model.scm.WorkItemPayload;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.handler.IssueHandler.JiraIssue;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps Jira Issue JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JiraIssueMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Maps search response to list of JiraIssue.
     */
    public List<JiraIssue> mapSearchResponse(JsonNode root) {
        List<JiraIssue> issues = new ArrayList<>();
        JsonNode values = root.get("issues");

        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                issues.add(mapIssue(node));
            }
        }
        return issues;
    }

    /**
     * Maps a single issue JSON node to DTO.
     */
    public JiraIssue mapIssue(JsonNode node) {
        JsonNode fields = node.get("fields");
        Map<String, Object> fieldMap = extractFields(fields);

        return new JiraIssue(
                node.get("id").asLong(),
                jsonParser.getString(node, "key"),
                jsonParser.getString(fields, "summary"),
                fieldMap
        );
    }

    /**
     * Maps search response to list of WorkItemPayload for sync.
     */
    public List<WorkItemPayload> mapToWorkItemPayloads(JsonNode root) {
        List<WorkItemPayload> rawItems = new ArrayList<>();
        JsonNode values = root.get("issues");

        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                rawItems.add(mapToWorkItemPayload(node));
            }
        }
        return rawItems;
    }

    /**
     * Maps a single issue JSON node to WorkItemPayload.
     */
    public WorkItemPayload mapToWorkItemPayload(JsonNode node) {
        String id = jsonParser.getString(node, "id");
        String key = jsonParser.getString(node, "key");

        // Extract updated date for sync logic
        Instant updated = Instant.now();
        if (node.has("fields") && node.get("fields").has("updated")) {
            String updatedStr = node.get("fields").get("updated").asText();
            try {
                updated = OffsetDateTime.parse(updatedStr, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).toInstant();
            } catch (Exception e) {
                try {
                    updated = Instant.parse(updatedStr);
                } catch (Exception e2) {
                    log.warn("Failed to parse updated date: {}", updatedStr);
                }
            }
        }

        return new WorkItemPayload(
                id,
                key,
                updated,
                node.toString() // Store RAW JSON payload
        );
    }

    /**
     * Extracts fields from JSON node to Map.
     */
    private Map<String, Object> extractFields(JsonNode fieldsNode) {
        Map<String, Object> fieldMap = new HashMap<>();
        if (fieldsNode != null) {
            fieldsNode.fields().forEachRemaining(entry ->
                    fieldMap.put(entry.getKey(), extractValue(entry.getValue())));
        }
        return fieldMap;
    }

    /**
     * Extracts value from JSON node.
     */
    private Object extractValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isObject()) {
            Map<String, Object> map = new HashMap<>();
            node.fields().forEachRemaining(entry ->
                    map.put(entry.getKey(), extractValue(entry.getValue())));
            return map;
        }
        if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            node.forEach(item -> list.add(extractValue(item)));
            return list;
        }
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        if (node.isInt()) {
            return node.asInt();
        }
        if (node.isLong()) {
            return node.asLong();
        }
        if (node.isDouble()) {
            return node.asDouble();
        }
        return node.asText();
    }
}
