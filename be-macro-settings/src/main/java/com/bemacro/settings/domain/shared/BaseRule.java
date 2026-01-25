package com.bemacro.settings.domain.shared;

import java.util.UUID;

/**
 * Base interface for all rule types across different bounded contexts.
 * Implemented by DevelopmentAtomicRule, SpecificationAtomicRule, etc.
 */
public interface BaseRule {
    
    UUID getId();
    
    String getCode();
    
    String getName();
    
    String getDescription();
    
    boolean isSystemDefined();
    
    boolean isEnabledByDefault();
}
