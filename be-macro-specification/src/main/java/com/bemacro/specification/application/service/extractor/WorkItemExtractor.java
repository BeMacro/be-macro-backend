package com.bemacro.specification.application.service.extractor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Strategy interface for extracting work item fields from provider-specific JSON.
 * Implementations handle Jira and Azure DevOps formats.
 */
public interface WorkItemExtractor {

    /**
     * Returns the provider name this extractor handles.
     */
    String getProviderName();

    /**
     * Extracts the work item key/ID.
     */
    String extractKey(Map<String, Object> data, String fallbackKey);

    /**
     * Extracts the project key.
     */
    String extractProjectKey(Map<String, Object> data, String itemKey);

    /**
     * Extracts the title/summary.
     */
    String extractTitle(Map<String, Object> data);

    /**
     * Extracts the work item type.
     */
    String extractType(Map<String, Object> data);

    /**
     * Extracts the current state/status.
     */
    String extractState(Map<String, Object> data);

    /**
     * Extracts the assignee display name.
     */
    String extractAssignee(Map<String, Object> data);

    /**
     * Extracts story points/effort.
     */
    Double extractPoints(Map<String, Object> data);

    /**
     * Extracts the web URL for the item.
     */
    String extractWebUrl(Map<String, Object> data);

    /**
     * Extracts the priority.
     */
    String extractPriority(Map<String, Object> data);

    /**
     * Extracts the creation timestamp.
     */
    Instant extractCreatedAt(Map<String, Object> data, Instant fallback);

    /**
     * Extracts the resolution/closed timestamp.
     */
    Instant extractResolvedAt(Map<String, Object> data);

    /**
     * Extracts the sprint ID.
     */
    default String extractSprintId(Map<String, Object> data) { return null; }

    /**
     * Extracts the sprint name.
     */
    default String extractSprintName(Map<String, Object> data) { return null; }

    /**
     * Extracts the reporter display name.
     */
    default String extractReporter(Map<String, Object> data) { return null; }

    /**
     * Extracts labels/tags.
     */
    default List<String> extractLabels(Map<String, Object> data) { return List.of(); }

    /**
     * State transition record.
     */
    record StateTransition(Instant timestamp, String fromState, String toState) {}

    /**
     * Extracts the state transition history.
     */
    List<StateTransition> extractStateHistory(Map<String, Object> data);
}
