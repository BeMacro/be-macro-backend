package com.bemacro.specification.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for phase configuration.
 * Represents a user-defined phase with active and wait statuses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfigDto {

    @NotBlank(message = "Phase name is required")
    private String name;

    /**
     * Statuses where work is actively being done.
     */
    @Builder.Default
    private List<String> activeStatuses = new ArrayList<>();

    /**
     * Statuses where work is blocked or waiting.
     */
    @Builder.Default
    private List<String> waitStatuses = new ArrayList<>();

    /**
     * Optional color for charts (hex format).
     */
    private String color;
}
