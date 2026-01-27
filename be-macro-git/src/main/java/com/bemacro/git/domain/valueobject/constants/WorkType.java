package com.bemacro.git.domain.valueobject.constants;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Constants for Work Types.
 */
@Getter
@RequiredArgsConstructor
public enum WorkType {
    NEW_WORK("NEW_WORK", "New Work"),
    CHURN("CHURN", "Churn"),
    REFACTOR("REFACTOR", "Refactor"),
    HELP_OTHERS("HELP_OTHERS", "Help Others");

    private final String code;
    private final String label;
}
