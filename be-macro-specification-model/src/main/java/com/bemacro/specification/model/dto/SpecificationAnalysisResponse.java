package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.AgileMethodology;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO for Specification Analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysisResponse {

    private UUID id;

    private UUID datasourceId;

    private String name;

    private AgileMethodology methodology;

    private List<PhaseConfigDto> reactionTimePhases;

    private List<PhaseConfigDto> cycleTimePhases;

    private List<String> doneStatuses;

    private DefectConfigDto defectConfig;

    private PolicyConfigDto policyConfig;

    private Instant createdAt;

    private Instant updatedAt;
}
