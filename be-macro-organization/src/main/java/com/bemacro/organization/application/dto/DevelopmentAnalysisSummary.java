package com.bemacro.organization.application.dto;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class DevelopmentAnalysisSummary {
    UUID analysisId;
    String name;
    String repositoryFullName;
    String platform;
}
