package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.AgileMethodology;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating or updating a Specification Analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysisRequest {

    @NotNull(message = "Datasource ID is required")
    private UUID datasourceId;

    @NotBlank(message = "Analysis name is required")
    private String name;

    @NotNull(message = "Methodology is required")
    private AgileMethodology methodology;

    @Valid
    private List<PhaseConfigDto> reactionTimePhases;

    @Valid
    @NotEmpty(message = "At least one cycle time phase is required")
    private List<PhaseConfigDto> cycleTimePhases;

    @NotEmpty(message = "At least one done status is required")
    private List<String> doneStatuses;

    private DefectConfigDto defectConfig;

    private PolicyConfigDto policyConfig;
}
