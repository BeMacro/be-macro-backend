package com.bemacro.dora.domain.entity;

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
public class DoraAnalysisDevelopmentLink {
    private UUID id;
    private UUID doraAnalysisId;
    private UUID developmentAnalysisId;
    private Instant createdAt;
}
