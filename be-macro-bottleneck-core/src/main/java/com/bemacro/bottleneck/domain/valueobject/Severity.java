package com.bemacro.bottleneck.domain.valueobject;

/**
 * Severity levels for bottleneck detection results.
 * Used across all modules (git, specification, etc.)
 */
public enum Severity {
    CRITICAL,
    WARNING,
    INFO,
    /** No bottleneck detected - rule passed */
    OK
}
