package com.bemacro.bottleneck.domain.valueobject;

/**
 * Categories for bottleneck type definitions (UI grouping).
 * Contract defined in core; which type belongs to which category is decided by the implementing module.
 */
public enum BottleneckDefinitionCategory {
    PR_FLOW,
    REVIEW_QUALITY,
    COMMIT_QUALITY,
    WELLBEING,
    KNOWLEDGE_RISK
}
