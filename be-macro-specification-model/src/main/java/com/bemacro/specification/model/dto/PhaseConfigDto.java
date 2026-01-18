package com.bemacro.specification.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for phase configuration (e.g., Coding, Review, Test phases).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfigDto {

    @NotBlank(message = "Phase name is required")
    private String name;

    @NotEmpty(message = "At least one column must be mapped to this phase")
    private List<String> columns;
}
