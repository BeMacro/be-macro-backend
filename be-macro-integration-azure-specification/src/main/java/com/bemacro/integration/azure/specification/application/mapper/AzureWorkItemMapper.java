package com.bemacro.integration.azure.specification.application.mapper;

import com.bemacro.integration.azure.specification.domain.AzureWorkItemDTO;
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
 * Maps Azure DevOps Work Item JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AzureWorkItemMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Extracts work item IDs from WIQL query response.
     */
    public List<Integer> extractWorkItemIds(JsonNode root) {
        List<Integer> ids = new ArrayList<>();
        JsonNode workItems = root.get("workItems");
        if (workItems != null && workItems.isArray()) {
            for (JsonNode node : workItems) {
                if (node.has("id")) {
                    ids.add(node.get("id").asInt());
                }
            }
        }
        return ids;
    }

    /**
     * Maps batch response to list of AzureWorkItemDTO.
     */
    public List<AzureWorkItemDTO> mapBatchResponse(JsonNode root) {
        List<AzureWorkItemDTO> result = new ArrayList<>();
        JsonNode values = root.get("value");
        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                result.add(mapWorkItem(node));
            }
        }
        return result;
    }

    /**
     * Maps a single work item JSON node to DTO.
     */
    public AzureWorkItemDTO mapWorkItem(JsonNode node) {
        Map<String, Object> fields = extractFields(node.get("fields"));

        return AzureWorkItemDTO.builder()
                .id(jsonParser.getInt(node, "id"))
                .rev(jsonParser.getInt(node, "rev"))
                .url(jsonParser.getString(node, "url"))
                .fields(fields)
                .build();
    }

    /**
     * Extracts fields from JSON node, handling nested objects.
     */
    private Map<String, Object> extractFields(JsonNode fieldsNode) {
        Map<String, Object> fields = new HashMap<>();
        if (fieldsNode == null) {
            return fields;
        }

        fieldsNode.fields().forEachRemaining(entry -> {
            JsonNode value = entry.getValue();
            if (value.isObject()) {
                // Handle complex objects (e.g., AssignedTo, CreatedBy)
                Map<String, Object> complex = new HashMap<>();
                value.fields().forEachRemaining(f ->
                    complex.put(f.getKey(), extractValue(f.getValue())));
                fields.put(entry.getKey(), complex);
            } else if (value.isArray()) {
                // Handle arrays
                List<Object> list = new ArrayList<>();
                value.forEach(item -> list.add(extractValue(item)));
                fields.put(entry.getKey(), list);
            } else {
                fields.put(entry.getKey(), extractValue(value));
            }
        });

        return fields;
    }

    /**
     * Extracts primitive value from JSON node.
     */
    private Object extractValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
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

    /**
     * Extracts common work item fields as convenience methods.
     */
    public String getTitle(AzureWorkItemDTO dto) {
        return getStringField(dto, "System.Title");
    }

    public String getState(AzureWorkItemDTO dto) {
        return getStringField(dto, "System.State");
    }

    public String getWorkItemType(AzureWorkItemDTO dto) {
        return getStringField(dto, "System.WorkItemType");
    }

    public String getAssignedTo(AzureWorkItemDTO dto) {
        Object assignedTo = dto.getFields().get("System.AssignedTo");
        if (assignedTo instanceof Map<?, ?> map) {
            return (String) map.get("displayName");
        }
        return null;
    }

    public String getChangedDate(AzureWorkItemDTO dto) {
        return getStringField(dto, "System.ChangedDate");
    }

    public String getCreatedDate(AzureWorkItemDTO dto) {
        return getStringField(dto, "System.CreatedDate");
    }

    private String getStringField(AzureWorkItemDTO dto, String fieldName) {
        Object value = dto.getFields().get(fieldName);
        return value != null ? value.toString() : null;
    }
}
