package com.bemacro.dora.presentation.dto;

import java.util.UUID;

public record DoraEnvironmentConfigResponse(
    UUID id,
    String environmentName,
    String environmentType,
    Boolean isProduction,
    Boolean enabled
) {}
