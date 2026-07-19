package com.bemacro.specification.application.service.extractor;

import com.bemacro.common.util.TimeUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Azure DevOps-specific work item extractor.
 * Handles Azure JSON format with fields like System.Title, System.State, etc.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AzureWorkItemExtractor implements WorkItemExtractor {

    private static final String PROVIDER_NAME = "AZURE_DEVOPS";

    // Azure field names
    private static final String FIELD_TEAM_PROJECT = "System.TeamProject";
    private static final String FIELD_TITLE = "System.Title";
    private static final String FIELD_WORK_ITEM_TYPE = "System.WorkItemType";
    private static final String FIELD_STATE = "System.State";
    private static final String FIELD_ASSIGNED_TO = "System.AssignedTo";
    private static final String FIELD_STORY_POINTS = "Microsoft.VSTS.Scheduling.StoryPoints";
    private static final String FIELD_EFFORT = "Microsoft.VSTS.Scheduling.Effort";
    private static final String FIELD_PRIORITY = "Microsoft.VSTS.Common.Priority";
    private static final String FIELD_CREATED_DATE = "System.CreatedDate";
    private static final String FIELD_RESOLVED_DATE = "Microsoft.VSTS.Common.ResolvedDate";
    private static final String FIELD_CLOSED_DATE = "Microsoft.VSTS.Common.ClosedDate";
    private static final String FIELD_CHANGED_DATE = "System.ChangedDate";

    private final ObjectMapper objectMapper;

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public String extractKey(Map<String, Object> data, String fallbackKey) {
        // Azure uses numeric IDs
        JsonNode node = toJsonNode(data);
        JsonNode id = node.path("id");
        return id.isMissingNode() ? fallbackKey : textOrNull(id);
    }

    @Override
    public String extractProjectKey(Map<String, Object> data, String itemKey) {
        JsonNode node = toJsonNode(data);
        return textOrNull(node.path("fields").path(FIELD_TEAM_PROJECT));
    }

    @Override
    public String extractTitle(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode title = node.path("fields").path(FIELD_TITLE);
        if (!title.isMissingNode() && !title.isNull()) {
            return title.asText();
        }
        return textOr(node.path("title"), "Untitled");
    }

    @Override
    public String extractType(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode type = node.path("fields").path(FIELD_WORK_ITEM_TYPE);
        if (!type.isMissingNode() && !type.isNull()) {
            return type.asText();
        }
        return textOr(node.path("type"), "Unknown");
    }

    @Override
    public String extractState(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode state = node.path("fields").path(FIELD_STATE);
        if (!state.isMissingNode() && !state.isNull()) {
            return state.asText();
        }
        return textOr(node.path("state"), "Unknown");
    }

    @Override
    public String extractAssignee(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode assignedTo = node.path("fields").path(FIELD_ASSIGNED_TO);
        if (!assignedTo.isMissingNode() && !assignedTo.isNull()) {
            JsonNode displayName = assignedTo.path("displayName");
            if (!displayName.isMissingNode() && !displayName.isNull()) {
                return displayName.asText();
            }
            return assignedTo.isTextual() ? assignedTo.asText() : assignedTo.toString();
        }
        return textOrNull(node.path("assignee"));
    }

    @Override
    public Double extractPoints(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode fields = node.path("fields");
        if (fields.isMissingNode() || fields.isNull()) return null;

        // Try Story Points first
        JsonNode storyPoints = fields.path(FIELD_STORY_POINTS);
        if (!storyPoints.isMissingNode() && !storyPoints.isNull()) {
            Double value = parseDouble(storyPoints);
            if (value != null) return value;
        }
        // Try Effort
        JsonNode effort = fields.path(FIELD_EFFORT);
        if (!effort.isMissingNode() && !effort.isNull()) {
            return parseDouble(effort);
        }
        return null;
    }

    @Override
    public String extractWebUrl(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode html = node.path("_links").path("html").path("href");
        if (!html.isMissingNode() && !html.isNull()) {
            return html.asText();
        }
        return textOrNull(node.path("url"));
    }

    @Override
    public String extractPriority(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode priority = node.path("fields").path(FIELD_PRIORITY);
        if (!priority.isMissingNode() && !priority.isNull()) {
            return priority.isTextual() ? priority.asText() : priority.toString();
        }
        return null;
    }

    @Override
    public Instant extractCreatedAt(Map<String, Object> data, Instant fallback) {
        JsonNode node = toJsonNode(data);
        JsonNode created = node.path("fields").path(FIELD_CREATED_DATE);
        if (!created.isMissingNode() && !created.isNull()) {
            Instant instant = TimeUtils.parseInstant(created.asText());
            if (instant != null) return instant;
        }
        return fallback;
    }

    @Override
    public Instant extractResolvedAt(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode fields = node.path("fields");
        if (fields.isMissingNode() || fields.isNull()) return null;

        JsonNode resolved = fields.path(FIELD_RESOLVED_DATE);
        if (!resolved.isMissingNode() && !resolved.isNull()) {
            Instant instant = TimeUtils.parseInstant(resolved.asText());
            if (instant != null) return instant;
        }
        JsonNode closed = fields.path(FIELD_CLOSED_DATE);
        if (!closed.isMissingNode() && !closed.isNull()) {
            return TimeUtils.parseInstant(closed.asText());
        }
        return null;
    }

    @Override
    public String extractSprintId(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode iterationId = node.path("fields").path("System.IterationId");
        if (!iterationId.isMissingNode() && !iterationId.isNull()) {
            return iterationId.asText();
        }
        return null;
    }

    @Override
    public String extractSprintName(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        return textOrNull(node.path("fields").path("System.IterationPath"));
    }

    @Override
    public String extractReporter(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode createdBy = node.path("fields").path("System.CreatedBy");
        if (!createdBy.isMissingNode() && !createdBy.isNull()) {
            JsonNode displayName = createdBy.path("displayName");
            if (!displayName.isMissingNode() && !displayName.isNull()) {
                return displayName.asText();
            }
            if (createdBy.isTextual()) {
                return createdBy.asText();
            }
            return createdBy.isObject() ? null : createdBy.toString();
        }
        return null;
    }

    @Override
    public List<String> extractLabels(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode tags = node.path("fields").path("System.Tags");
        if (tags.isTextual() && StringUtils.isNotBlank(tags.asText())) {
            return Arrays.stream(tags.asText().split(";"))
                    .map(String::trim)
                    .filter(StringUtils::isNotBlank)
                    .toList();
        }
        return List.of();
    }

    @Override
    public List<StateTransition> extractStateHistory(Map<String, Object> data) {
        List<StateTransition> transitions = new ArrayList<>();
        JsonNode node = toJsonNode(data);
        JsonNode revisions = node.path("revisions");
        if (!revisions.isArray() || revisions.isEmpty()) {
            return transitions;
        }

        String workItemId = textOr(node.path("id"), textOr(node.path("key"), "unknown"));
        String previousState = null;
        int parseFailures = 0;
        for (JsonNode revision : revisions) {
            try {
                JsonNode fields = revision.path("fields");
                JsonNode stateNode = fields.path(FIELD_STATE);
                JsonNode changedDateNode = fields.path(FIELD_CHANGED_DATE);
                if (stateNode.isMissingNode() || stateNode.isNull()) {
                    continue;
                }
                String state = stateNode.asText();
                Instant timestamp = TimeUtils.parseInstant(changedDateNode.asText(null));

                if (timestamp != null && state != null && !state.equals(previousState)) {
                    transitions.add(new StateTransition(timestamp, previousState, state));
                    previousState = state;
                }
            } catch (RuntimeException e) {
                parseFailures++;
                log.warn("Failed to parse Azure revision entry for work item {}", workItemId, e);
            }
        }

        if (parseFailures > 0) {
            log.warn("Azure state history extraction completed with {} parse failures out of {} revisions for work item {}",
                    parseFailures, revisions.size(), workItemId);
        }

        return transitions;
    }

    /**
     * Checks if the data appears to be from Azure DevOps.
     */
    public static boolean isAzureData(Map<String, Object> data) {
        if (!data.containsKey("fields")) return false;
        Object fields = data.get("fields");
        if (!(fields instanceof Map<?, ?> fieldsMap)) return false;
        // Check for Azure-specific field prefixes
        return fieldsMap.keySet().stream()
                .anyMatch(key -> key.toString().startsWith("System.")
                        || key.toString().startsWith("Microsoft.VSTS."));
    }

    private JsonNode toJsonNode(Map<String, Object> data) {
        return objectMapper.valueToTree(data);
    }

    private static String textOrNull(JsonNode node) {
        return (node == null || node.isMissingNode() || node.isNull()) ? null : node.asText();
    }

    private static String textOr(JsonNode node, String defaultValue) {
        return (node == null || node.isMissingNode() || node.isNull()) ? defaultValue : node.asText();
    }

    private static Double parseDouble(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        if (node.isNumber()) return node.asDouble();
        try {
            return Double.parseDouble(node.asText());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}