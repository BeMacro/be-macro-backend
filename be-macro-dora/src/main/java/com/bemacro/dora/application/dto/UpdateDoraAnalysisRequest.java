package com.bemacro.dora.application.dto;

import java.util.List;
import java.util.UUID;

public record UpdateDoraAnalysisRequest(
    String name,
    String description,
    String projectIdentifier,
    List<UUID> developmentAnalysisIds,
    Integer fetchIntervalMinutes
) {}