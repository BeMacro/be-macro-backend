package com.bemacro.specification.application.service.extractor;

import com.bemacro.common.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Azure DevOps-specific work item extractor.
 * Handles Azure JSON format with fields like System.Title, System.State, etc.
 */
@Slf4j
@Component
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

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public String extractKey(Map<String, Object> data, String fallbackKey) {
        // Azure uses numeric IDs
        return (String) data.getOrDefault("id", fallbackKey);
    }

    @Override
    public String extractProjectKey(Map<String, Object> data, String itemKey) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_TEAM_PROJECT)) {
            return (String) fields.get(FIELD_TEAM_PROJECT);
        }
        return null;
    }

    @Override
    public String extractTitle(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_TITLE)) {
            return (String) fields.get(FIELD_TITLE);
        }
        return (String) data.getOrDefault("title", "Untitled");
    }

    @Override
    public String extractType(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_WORK_ITEM_TYPE)) {
            return (String) fields.get(FIELD_WORK_ITEM_TYPE);
        }
        return (String) data.getOrDefault("type", "Unknown");
    }

    @Override
    public String extractState(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_STATE)) {
            return (String) fields.get(FIELD_STATE);
        }
        return (String) data.getOrDefault("state", "Unknown");
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractAssignee(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_ASSIGNED_TO)) {
            Object assignedTo = fields.get(FIELD_ASSIGNED_TO);
            if (assignedTo instanceof Map) {
                return (String) ((Map<?, ?>) assignedTo).get("displayName");
            }
            return String.valueOf(assignedTo);
        }
        return (String) data.getOrDefault("assignee", null);
    }

    @Override
    public Double extractPoints(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields == null) return null;

        // Try Story Points first
        if (fields.containsKey(FIELD_STORY_POINTS)) {
            return parseDouble(fields.get(FIELD_STORY_POINTS));
        }
        // Try Effort
        if (fields.containsKey(FIELD_EFFORT)) {
            return parseDouble(fields.get(FIELD_EFFORT));
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractWebUrl(Map<String, Object> data) {
        if (data.containsKey("_links")) {
            Map<String, Object> links = (Map<String, Object>) data.get("_links");
            if (links != null && links.containsKey("html")) {
                Map<String, Object> html = (Map<String, Object>) links.get("html");
                if (html != null) {
                    return (String) html.get("href");
                }
            }
        }
        return (String) data.getOrDefault("url", null);
    }

    @Override
    public String extractPriority(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_PRIORITY)) {
            return String.valueOf(fields.get(FIELD_PRIORITY));
        }
        return null;
    }

    @Override
    public Instant extractCreatedAt(Map<String, Object> data, Instant fallback) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey(FIELD_CREATED_DATE)) {
            Instant instant = TimeUtils.parseInstant((String) fields.get(FIELD_CREATED_DATE));
            if (instant != null) return instant;
        }
        return fallback;
    }

    @Override
    public Instant extractResolvedAt(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields == null) return null;

        if (fields.containsKey(FIELD_RESOLVED_DATE)) {
            return TimeUtils.parseInstant((String) fields.get(FIELD_RESOLVED_DATE));
        }
        if (fields.containsKey(FIELD_CLOSED_DATE)) {
            return TimeUtils.parseInstant((String) fields.get(FIELD_CLOSED_DATE));
        }
        return null;
    }

    @Override
    public String extractSprintId(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("System.IterationId")) {
            Object id = fields.get("System.IterationId");
            return id != null ? String.valueOf(id) : null;
        }
        return null;
    }

    @Override
    public String extractSprintName(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("System.IterationPath")) {
            return (String) fields.get("System.IterationPath");
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String extractReporter(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("System.CreatedBy")) {
            Object createdBy = fields.get("System.CreatedBy");
            if (createdBy instanceof Map) {
                return (String) ((Map<?, ?>) createdBy).get("displayName");
            }
            if (createdBy != null) {
                return String.valueOf(createdBy);
            }
        }
        return null;
    }

    @Override
    public List<String> extractLabels(Map<String, Object> data) {
        Map<String, Object> fields = getFields(data);
        if (fields != null && fields.containsKey("System.Tags")) {
            Object tags = fields.get("System.Tags");
            if (tags instanceof String tagsStr && !tagsStr.isBlank()) {
                return java.util.Arrays.stream(tagsStr.split(";"))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();
            }
        }
        return List.of();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<StateTransition> extractStateHistory(Map<String, Object> data) {
        List<StateTransition> transitions = new ArrayList<>();

        if (!data.containsKey("revisions")) {
            return transitions;
        }

        try {
            List<Map<String, Object>> revisions = (List<Map<String, Object>>) data.get("revisions");
            if (revisions == null || revisions.isEmpty()) return transitions;

            String previousState = null;
            for (Map<String, Object> revision : revisions) {
                Map<String, Object> fields = (Map<String, Object>) revision.get("fields");
                if (fields == null) continue;

                String state = (String) fields.get(FIELD_STATE);
                String changedDate = (String) fields.get(FIELD_CHANGED_DATE);
                Instant timestamp = TimeUtils.parseInstant(changedDate);

                if (state != null && timestamp != null && !state.equals(previousState)) {
                    transitions.add(new StateTransition(timestamp, previousState, state));
                    previousState = state;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract Azure state history", e);
        }

        return transitions;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getFields(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            return (Map<String, Object>) data.get("fields");
        }
        return null;
    }

    private Double parseDouble(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Checks if the data appears to be from Azure DevOps.
     */
    public static boolean isAzureData(Map<String, Object> data) {
        if (!data.containsKey("fields")) return false;
        Object fields = data.get("fields");
        if (!(fields instanceof Map)) return false;
        Map<?, ?> fieldsMap = (Map<?, ?>) fields;
        // Check for Azure-specific field prefixes
        return fieldsMap.keySet().stream()
                .anyMatch(key -> key.toString().startsWith("System.") || 
                                 key.toString().startsWith("Microsoft.VSTS."));
    }
}
