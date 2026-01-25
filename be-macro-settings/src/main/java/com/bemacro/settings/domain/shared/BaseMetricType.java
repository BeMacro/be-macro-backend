package com.bemacro.settings.domain.shared;

/**
 * Base interface for metric types across different bounded contexts.
 * Implemented by DevelopmentMetricType, SpecificationMetricType, etc.
 */
public interface BaseMetricType {
    
    String name();
    
    String getDisplayName();
    
    String getDescription();
}
