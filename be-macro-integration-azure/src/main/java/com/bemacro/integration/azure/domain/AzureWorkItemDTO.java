package com.bemacro.integration.azure.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * DTO for Azure Work Item.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureWorkItemDTO {

    private Integer id;
    private Integer rev;
    private String url;
    private Map<String, Object> fields;

    // Common field accessors
    public String getTitle() {
        return fields != null ? (String) fields.get("System.Title") : null;
    }

    public String getState() {
        return fields != null ? (String) fields.get("System.State") : null;
    }

    public String getWorkItemType() {
        return fields != null ? (String) fields.get("System.WorkItemType") : null;
    }

    public String getAssignedTo() {
        if (fields == null)
            return null;
        Object assignedTo = fields.get("System.AssignedTo");
        if (assignedTo instanceof Map) {
            return (String) ((Map<?, ?>) assignedTo).get("displayName");
        }
        return null;
    }

    public String getPriority() {
        return fields != null ? String.valueOf(fields.get("Microsoft.VSTS.Common.Priority")) : null;
    }

    public String getIterationPath() {
        return fields != null ? (String) fields.get("System.IterationPath") : null;
    }

    public String getAreaPath() {
        return fields != null ? (String) fields.get("System.AreaPath") : null;
    }
}
