package com.bemacro.dora.infrastructure.adapter.web.dto;

import com.bemacro.dora.model.enums.CicdPlatform;
import com.bemacro.dora.model.enums.EnvironmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateDoraAnalysisRequest(
    @NotBlank String name,
    String description,
    @NotNull UUID cicdDatasourceId,
    @NotNull CicdPlatform cicdPlatform,
    String projectIdentifier,
    List<UUID> developmentAnalysisIds,
    List<EnvironmentConfigRequest> environments,
    Integer fetchIntervalMinutes
) {
    public record EnvironmentConfigRequest(
        @NotBlank String environmentName,
        @NotNull EnvironmentType environmentType,
        boolean isProduction
    ) {}
}
