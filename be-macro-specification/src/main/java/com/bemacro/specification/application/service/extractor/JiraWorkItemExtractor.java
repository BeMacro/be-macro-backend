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
import java.util.List;
import java.util.Map;

/**
 * Jira-specific work item extractor.
 * Handles Jira JSON format with fields like issuetype, status, changelog, etc.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JiraWorkItemExtractor implements WorkItemExtractor {

    private static final String PROVIDER_NAME = "JIRA";

    private final ObjectMapper objectMapper;

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public String extractKey(Map<String, Object> data, String fallbackKey) {
        JsonNode node = toJsonNode(data);
        JsonNode key = node.path("key");
        return key.isMissingNode() ? fallbackKey : textOrNull(key);
    }

    @Override
    public String extractProjectKey(Map<String, Object> data, String itemKey) {
        // Jira: Extract from key prefix (e.g., "PROJ-123" -> "PROJ")
        if (StringUtils.isNotBlank(itemKey) && itemKey.contains("-")) {
            return itemKey.substring(0, itemKey.lastIndexOf('-'));
        }
        return null;
    }

    @Override
    public String extractTitle(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode fields = node.path("fields");
        JsonNode summary = fields.path("summary");
        if (!summary.isMissingNode() && !summary.isNull()) {
            return summary.asText();
        }
        return textOr(node.path("title"), "Untitled");
    }

    @Override
    public String extractType(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode typeNode = node.path("fields").path("issuetype").path("name");
        if (!typeNode.isMissingNode() && !typeNode.isNull()) {
            return typeNode.asText();
        }
        return textOr(node.path("type"), "Unknown");
    }

    @Override
    public String extractState(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode statusName = node.path("fields").path("status").path("name");
        if (!statusName.isMissingNode() && !statusName.isNull()) {
            return statusName.asText();
        }
        return textOr(node.path("state"), "Unknown");
    }

    @Override
    public String extractAssignee(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode assignee = node.path("fields").path("assignee");
        if (!assignee.isMissingNode() && !assignee.isNull()) {
            JsonNode displayName = assignee.path("displayName");
            if (!displayName.isMissingNode() && !displayName.isNull()) {
                return displayName.asText();
            }
            return assignee.isTextual() ? assignee.asText() : assignee.toString();
        }
        return textOrNull(node.path("assignee"));
    }

    @Override
    public Double extractPoints(Map<String, Object> data) {
        // Jira story points are often in custom fields like customfield_10016
        // This would need configuration to map correctly
        // For now, return null as custom field IDs vary per instance
        return null;
    }

    @Override
    public String extractWebUrl(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode self = node.path("self");
        if (self.isTextual() && self.asText().contains("/rest/api/")) {
            return self.asText().replaceFirst("/rest/api/[^/]+/issue/", "/browse/");
        }
        return textOrNull(node.path("url"));
    }

    @Override
    public String extractPriority(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode priority = node.path("fields").path("priority");
        if (!priority.isMissingNode() && !priority.isNull()) {
            JsonNode name = priority.path("name");
            if (!name.isMissingNode() && !name.isNull()) {
                return name.asText();
            }
            return priority.isTextual() ? priority.asText() : priority.toString();
        }
        return null;
    }

    @Override
    public Instant extractCreatedAt(Map<String, Object> data, Instant fallback) {
        JsonNode node = toJsonNode(data);
        JsonNode created = node.path("fields").path("created");
        if (!created.isMissingNode() && !created.isNull()) {
            Instant instant = TimeUtils.parseInstant(created.asText());
            if (instant != null) return instant;
        }
        return fallback;
    }

    @Override
    public Instant extractResolvedAt(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode resolutionDate = node.path("fields").path("resolutiondate");
        if (!resolutionDate.isMissingNode() && !resolutionDate.isNull()) {
            return TimeUtils.parseInstant(resolutionDate.asText());
        }
        return null;
    }

    @Override
    public String extractSprintId(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode sprint = node.path("fields").path("sprint");
        if (sprint.isObject()) {
            JsonNode id = sprint.path("id");
            if (!id.isMissingNode() && !id.isNull()) {
                return id.asText();
            }
        }
        return null;
    }

    @Override
    public String extractSprintName(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode sprint = node.path("fields").path("sprint");
        if (sprint.isObject()) {
            JsonNode name = sprint.path("name");
            if (!name.isMissingNode() && !name.isNull()) {
                return name.asText();
            }
        }
        return null;
    }

    @Override
    public String extractReporter(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode reporter = node.path("fields").path("reporter");
        if (!reporter.isMissingNode() && !reporter.isNull()) {
            JsonNode displayName = reporter.path("displayName");
            if (!displayName.isMissingNode() && !displayName.isNull()) {
                return displayName.asText();
            }
            if (reporter.isTextual()) {
                return reporter.asText();
            }
            return reporter.isObject() ? null : reporter.toString();
        }
        return null;
    }

    @Override
    public List<String> extractLabels(Map<String, Object> data) {
        JsonNode node = toJsonNode(data);
        JsonNode labels = node.path("fields").path("labels");
        if (labels.isArray()) {
            List<String> result = new ArrayList<>(labels.size());
            for (JsonNode label : labels) {
                if (!label.isNull()) {
                    result.add(label.asText());
                }
            }
            return result;
        }
        return List.of();
    }

    @Override
    public List<StateTransition> extractStateHistory(Map<String, Object> data) {
        List<StateTransition> transitions = new ArrayList<>();
        JsonNode node = toJsonNode(data);
        JsonNode changelog = node.path("changelog");
        if (changelog.isMissingNode() || changelog.isNull()) {
            return transitions;
        }

        JsonNode histories = changelog.path("histories");
        if (!histories.isArray()) {
            return transitions;
        }

        String workItemKey = textOr(node.path("key"), "unknown");
        int parseFailures = 0;
        for (JsonNode history : histories) {
            Instant timestamp = TimeUtils.parseInstant(history.path("created").asText(null));
            JsonNode items = history.path("items");
            if (!items.isArray()) continue;

            for (JsonNode item : items) {
                try {
                    String field = item.path("field").asText(null);
                    if (!"status".equalsIgnoreCase(field)) {
                        continue;
                    }
                    String fromState = textOrNull(item.path("fromString"));
                    String toState = textOrNull(item.path("toString"));
                    if (timestamp != null && toState != null) {
                        transitions.add(new StateTransition(timestamp, fromState, toState));
                    }
                } catch (RuntimeException e) {
                    parseFailures++;
                    log.warn("Failed to parse Jira transition entry for work item {}", workItemKey, e);
                }
            }
        }

        if (parseFailures > 0) {
            log.warn("Jira state history extraction completed with {} parse failures out of {} history entries for work item {}",
                    parseFailures, histories.size(), workItemKey);
        }

        transitions.sort((a, b) -> a.timestamp().compareTo(b.timestamp()));
        return transitions;
    }

    /**
     * Checks if the data appears to be from Jira.
     */
    public static boolean isJiraData(Map<String, Object> data) {
        return data.containsKey("key") && data.containsKey("fields")
                && (data.containsKey("issuetype") || data.get("fields") instanceof Map<?, ?>);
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
}