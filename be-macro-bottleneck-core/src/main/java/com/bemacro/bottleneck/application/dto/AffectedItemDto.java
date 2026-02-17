package com.bemacro.bottleneck.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Abstract representation of an item affected by a bottleneck.
 * Domain-agnostic - modules define what an "item" means in their context.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffectedItemDto {

    /** Unique identifier of the item. */
    private String id;

    /** Display name for the item. */
    private String displayName;

    /** Subject type (module-defined). */
    private String subjectType;

    /** URL to the item in the external system. */
    private String url;

    /** Row-level severity (CRITICAL, WARNING). */
    private String severity;

    /**
     * Additional metadata (module-defined).
     * Each module provides relevant fields for its domain.
     */
    private Map<String, Object> metadata;
}
