package com.bemacro.dora.infrastructure.adapter.web.dto;

import com.bemacro.dora.model.enums.CicdPlatform;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraAnalysisResponse {
    private UUID id;
    private UUID cicdDatasourceId;
    private String name;
    private String description;
    private CicdPlatform cicdPlatform;
    private String projectIdentifier;
    private DoraAnalysisStatus status;
    private Boolean schedulerEnabled;
    private Integer fetchIntervalMinutes;
    private Instant lastSyncAt;
    private String lastError;
    private Long totalDeployments;
    private Instant createdAt;
    private Instant updatedAt;
}
