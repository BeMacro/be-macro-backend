package com.bemacro.dora.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Type of deployment environment.
 */
@Getter
@RequiredArgsConstructor
public enum EnvironmentType {

    PRODUCTION("Production"),
    STAGING("Staging"),
    DEVELOPMENT("Development"),
    QA("QA"),
    CUSTOM("Custom");

    private final String displayName;

    public boolean isProduction() {
        return this == PRODUCTION;
    }
}
