package com.bemacro.integration.core.presentation.model.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Canonical Team model for Azure DevOps Teams.
 * Teams scope boards, iterations, and area paths within a project.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Team {

    /**
     * Team ID (GUID format for Azure DevOps).
     */
    private String id;

    /**
     * Team name.
     */
    private String name;

    /**
     * Team description.
     */
    private String description;

    /**
     * Parent project ID.
     */
    private String projectId;

    /**
     * Parent project name.
     */
    private String projectName;
}
