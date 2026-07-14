package com.bemacro.git.domain.valueobject.constants;

/**
 * Classifies a git analysis failure by whether retrying would plausibly help.
 *
 * PERMANENT — the underlying object is deterministically missing or corrupt in the
 * repository; retrying the same operation will fail again.
 * TRANSIENT — an I/O or API-level failure (disk hiccup, lock contention, etc.) that
 * may succeed on a subsequent attempt.
 *
 * NOTE: this classification currently drives only logging and counters — no retry
 * mechanism consumes it (see tasks/analysis-report.md, Faz B / YAGNI).
 */
public enum FailureClassification {
    PERMANENT,
    TRANSIENT
}
