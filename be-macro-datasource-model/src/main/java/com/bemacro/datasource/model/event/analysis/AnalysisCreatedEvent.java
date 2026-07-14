package com.bemacro.datasource.model.event.analysis;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisCreatedEvent {
    private UUID analysisId;
    private UUID datasourceId;
    private String analysisName; // For display purposes
}
