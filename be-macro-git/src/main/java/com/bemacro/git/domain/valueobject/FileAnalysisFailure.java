package com.bemacro.git.domain.valueobject;

import com.bemacro.git.domain.valueobject.constants.FailureClassification;

/**
 * Records a single file- or commit-level analysis failure so it can be counted
 * and surfaced instead of silently disappearing behind a {@code null}/empty return.
 *
 * @param filePath       path of the file that failed to analyze (or a diff-discovery
 *                       marker when the failure occurred before a file could be identified)
 * @param classification PERMANENT vs TRANSIENT, see {@link FailureClassification}
 * @param message        original exception message, for diagnostics
 */
public record FileAnalysisFailure(String filePath, FailureClassification classification, String message) {
}
