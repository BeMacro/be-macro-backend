package com.bemacro.dora.presentation.dto.cicd;

public record EnvironmentResponse(
    String externalId,
    String name,
    String type
) {}
