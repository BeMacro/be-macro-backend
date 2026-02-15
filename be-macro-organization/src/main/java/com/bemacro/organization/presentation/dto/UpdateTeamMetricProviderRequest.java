package com.bemacro.organization.presentation.dto;

public record UpdateTeamMetricProviderRequest(
    String name,
    Boolean enabled
) {}
