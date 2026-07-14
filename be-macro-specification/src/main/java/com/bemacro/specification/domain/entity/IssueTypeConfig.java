package com.bemacro.specification.domain.entity;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Embeddable for issue type classification configuration.
 * Defines how different issue types are categorized.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueTypeConfig {

    /**
     * Issue types that represent feature work (Story, Feature, Epic, etc.).
     */
    @Builder.Default
    private List<String> featureTypes = new ArrayList<>();

    /**
     * Issue types that represent task work (Task, Sub-task, etc.).
     */
    @Builder.Default
    private List<String> taskTypes = new ArrayList<>();

    /**
     * Issue types that represent bugs (Bug, Defect, Incident, etc.).
     */
    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();
}
