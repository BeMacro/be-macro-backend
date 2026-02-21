package com.bemacro.integration.core.presentation.model.cicd;

/**
 * Canonical environment response from CI/CD platforms.
 */
public record EnvironmentResponse(
    String externalId,
    String name,
    String type
) {}
