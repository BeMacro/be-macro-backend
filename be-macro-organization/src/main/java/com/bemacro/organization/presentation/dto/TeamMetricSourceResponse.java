package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.AnalysisType;

import java.util.UUID;

public record TeamMetricSourceResponse(
    UUID id,
    UUID analysisId,
    AnalysisType analysisType,
    Boolean enabled
) {}
