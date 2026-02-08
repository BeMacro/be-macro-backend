package com.bemacro.bottleneck.domain.shared;

import java.util.UUID;

/**
 * Base interface for atomic rules.
 * Scope is by module/URL; no domain field at entity level.
 */
public interface BaseRule {
    UUID getId();

    String getCode();

    String getName();

    String getDescription();

    boolean isSystemDefined();

    boolean isEnabledByDefault();
}
