package com.bemacro.bottleneck.application.port.input;

/**
 * Provides the current "created by" / "updated by" actor for audit.
 * Implementing module can resolve from security context; core default is "system".
 */
public interface CreatedByProvider {

    String getCreatedBy();
}
