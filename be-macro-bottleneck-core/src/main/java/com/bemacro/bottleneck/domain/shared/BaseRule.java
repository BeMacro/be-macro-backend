package com.bemacro.bottleneck.domain.shared;

import java.util.UUID;

/**
 * Base interface for atomic rules across different domains.
 */
public interface BaseRule {
    UUID getId();

    String getCode();

    String getName();

    String getDescription();

    String getDomain();

    boolean isSystemDefined();

    boolean isEnabledByDefault();
}
