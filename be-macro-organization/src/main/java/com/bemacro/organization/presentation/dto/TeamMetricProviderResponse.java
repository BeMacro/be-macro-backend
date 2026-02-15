package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.AnalysisType;

import java.util.List;
import java.util.UUID;

public record TeamMetricProviderResponse(
    UUID id,
    UUID teamId,
    String name,
    Boolean enabled,
    List<TeamMetricSourceResponse> sources
) {}
