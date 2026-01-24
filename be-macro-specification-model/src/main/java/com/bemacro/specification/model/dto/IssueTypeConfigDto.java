package com.bemacro.specification.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for issue type classification configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueTypeConfigDto {

    /**
     * Issue types representing features (Story, Feature, Epic, etc.).
     */
    @Builder.Default
    private List<String> featureTypes = new ArrayList<>();

    /**
     * Issue types representing tasks (Task, Sub-task, etc.).
     */
    @Builder.Default
    private List<String> taskTypes = new ArrayList<>();

    /**
     * Issue types representing bugs (Bug, Defect, etc.).
     */
    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();
}
