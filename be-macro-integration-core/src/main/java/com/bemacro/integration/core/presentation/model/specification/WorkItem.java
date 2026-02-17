package com.bemacro.integration.core.presentation.model.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Canonical work item from specification integrations (Jira, Azure Boards).
 * Same structure regardless of source; used for sync and board-backed analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkItem {
    private String id;
    private String key;
    /**
     * Source project key for this work item.
     * Important for multi-project analyses to track item origin.
     */
    private String projectKey;
    private String type;
    private String state;
    private Instant updatedAt;
    private Map<String, Object> fields;
    private String rawJsonPayload;
}
