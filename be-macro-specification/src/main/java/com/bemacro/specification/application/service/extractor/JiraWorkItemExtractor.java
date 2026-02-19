package com.bemacro.specification.application.service.extractor;

import com.bemacro.common.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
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
public class JiraWorkItemExtractor implements WorkItemExtractor {

    private static final String PROVIDER_NAME = "JIRA";

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public String extractKey(Map<String, Object> data, String fallbackKey) {
        return (String) data.getOrDefault("key", fallbackKey);
    }

    @Override
    public String extractProjectKey(Map<String, Object> data, String itemKey) {
        // Jira: Extract from key prefix (e.g., "PROJ-123" -> "PROJ")
        if (itemKey != null && itemKey.contains("-")) {
            return itemKey.substring(0, itemKey.lastIndexOf('-'));
        }
        return null;
    }

    @Override
    public String extractTitle(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("summary")) {
            return (String) fields.get("summary");
        }
        return (String) data.getOrDefault("title", "Untitled");
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractType(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("issuetype")) {
            Map<String, Object> typeObj = (Map<String, Object>) fields.get("issuetype");
            if (typeObj != null) {
                return (String) typeObj.get("name");
            }
        }
        return (String) data.getOrDefault("type", "Unknown");
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractState(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("status")) {
            Map<String, Object> statusObj = (Map<String, Object>) fields.get("status");
            if (statusObj != null) {
                return (String) statusObj.get("name");
            }
        }
        return (String) data.getOrDefault("state", "Unknown");
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractAssignee(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("assignee")) {
            Object assigneeObj = fields.get("assignee");
            if (assigneeObj instanceof Map) {
                return (String) ((Map<?, ?>) assigneeObj).get("displayName");
            }
            return String.valueOf(assigneeObj);
        }
        return (String) data.getOrDefault("assignee", null);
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
        if (data.containsKey("self")) {
            String self = (String) data.get("self");
            if (self != null && self.contains("/rest/api/")) {
                return self.replaceFirst("/rest/api/[^/]+/issue/", "/browse/");
            }
        }
        return (String) data.getOrDefault("url", null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractPriority(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("priority")) {
            Object priority = fields.get("priority");
            if (priority instanceof Map) {
                return (String) ((Map<?, ?>) priority).get("name");
            }
            return String.valueOf(priority);
        }
        return null;
    }

    @Override
    public Instant extractCreatedAt(Map<String, Object> data, Instant fallback) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("created")) {
            Instant instant = TimeUtils.parseInstant((String) fields.get("created"));
            if (instant != null) return instant;
        }
        return fallback;
    }

    @Override
    public Instant extractResolvedAt(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null) {
            if (fields.containsKey("resolutiondate")) {
                return TimeUtils.parseInstant((String) fields.get("resolutiondate"));
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractSprintId(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("sprint")) {
            Object sprint = fields.get("sprint");
            if (sprint instanceof Map) {
                Object id = ((Map<?, ?>) sprint).get("id");
                return id != null ? String.valueOf(id) : null;
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractSprintName(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("sprint")) {
            Object sprint = fields.get("sprint");
            if (sprint instanceof Map) {
                return (String) ((Map<?, ?>) sprint).get("name");
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractReporter(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("reporter")) {
            Object reporterObj = fields.get("reporter");
            if (reporterObj instanceof Map) {
                return (String) ((Map<?, ?>) reporterObj).get("displayName");
            }
            if (reporterObj != null) {
                return String.valueOf(reporterObj);
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> extractLabels(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("labels")) {
            Object labelsObj = fields.get("labels");
            if (labelsObj instanceof List) {
                return ((List<?>) labelsObj).stream()
                        .filter(l -> l != null)
                        .map(Object::toString)
                        .toList();
            }
        }
        return List.of();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<StateTransition> extractStateHistory(Map<String, Object> data) {
        List<StateTransition> transitions = new ArrayList<>();

        if (!data.containsKey("changelog")) {
            return transitions;
        }

        try {
            Map<String, Object> changelog = (Map<String, Object>) data.get("changelog");
            if (changelog == null) return transitions;

            List<Map<String, Object>> histories = (List<Map<String, Object>>) changelog.get("histories");
            if (histories == null) return transitions;

            for (Map<String, Object> history : histories) {
                Instant timestamp = TimeUtils.parseInstant((String) history.get("created"));
                List<Map<String, Object>> items = (List<Map<String, Object>>) history.get("items");
                if (items == null) continue;

                for (Map<String, Object> item : items) {
                    String field = (String) item.get("field");
                    if ("status".equalsIgnoreCase(field)) {
                        String fromState = (String) item.get("fromString");
                        String toState = (String) item.get("toString");
                        if (timestamp != null && toState != null) {
                            transitions.add(new StateTransition(timestamp, fromState, toState));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract Jira state history", e);
        }

        transitions.sort((a, b) -> a.timestamp().compareTo(b.timestamp()));
        return transitions;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getFields(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            return (Map<String, Object>) data.get("fields");
        }
        return null;
    }

    /**
     * Checks if the data appears to be from Jira.
     */
    public static boolean isJiraData(Map<String, Object> data) {
        return data.containsKey("key") && data.containsKey("fields") && 
               (data.containsKey("issuetype") || data.get("fields") instanceof Map);
    }
}
