package com.bemacro.specification.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Embeddable for issue type classification configuration.
 * Defines how different issue types are categorized.
 */
@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueTypeConfig {

    /**
     * Issue types that represent feature work (Story, Feature, Epic, etc.).
     */
    @ElementCollection
    @CollectionTable(name = "issue_type_config_features", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> featureTypes = new ArrayList<>();

    /**
     * Issue types that represent task work (Task, Sub-task, etc.).
     */
    @ElementCollection
    @CollectionTable(name = "issue_type_config_tasks", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> taskTypes = new ArrayList<>();

    /**
     * Issue types that represent bugs (Bug, Defect, Incident, etc.).
     */
    @ElementCollection
    @CollectionTable(name = "issue_type_config_bugs", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();
}
