package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.PhaseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfigDto {

    @NotNull(message = "Phase type is required")
    private PhaseType phaseType;

    @NotBlank(message = "Phase name is required")
    private String name;

    private Integer sortOrder;

    @Builder.Default
    private List<String> activeStatuses = new ArrayList<>();

    @Builder.Default
    private List<String> waitStatuses = new ArrayList<>();

    private String color;
}
