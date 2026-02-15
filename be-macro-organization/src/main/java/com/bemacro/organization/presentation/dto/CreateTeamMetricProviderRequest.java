package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.AnalysisType;

import java.util.List;
import java.util.UUID;

public record CreateTeamMetricProviderRequest(
    String name,
    Boolean enabled,
    List<SourceRequest> sources
) {
    public record SourceRequest(
        UUID analysisId,
        AnalysisType analysisType,
        Boolean enabled
    ) {}
}
