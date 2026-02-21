package com.bemacro.dora.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Status of a deployment.
 */
@Getter
@RequiredArgsConstructor
public enum DeploymentStatus {

    SUCCESS("Success"),
    FAILURE("Failure"),
    ROLLBACK("Rollback"),
    IN_PROGRESS("In Progress"),
    CANCELLED("Cancelled");

    private final String displayName;

    public boolean isFailed() {
        return this == FAILURE || this == ROLLBACK;
    }

    public boolean isSuccessful() {
        return this == SUCCESS;
    }
}
