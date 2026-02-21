package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Category of integration/datasource.
 * Used to filter datasources based on their purpose:
 * - SCM: Source Code Management (GitHub, GitLab, Bitbucket, Azure DevOps Repos)
 * - SPECIFICATION: Project/Issue tracking (Jira, Azure DevOps Boards)
 */
@Getter
@RequiredArgsConstructor
public enum IntegrationCategory {

    /**
     * Source Code Management integrations.
     * Used for development analysis (commits, pull requests, repositories).
     */
    SCM("Source Code Management"),

    /**
     * Specification/Issue tracking integrations.
     * Used for specification analysis (work items, boards, sprints).
     */
    SPECIFICATION("Specification"),

    /**
     * CI/CD integrations.
     * Used for DORA metrics (deployments, pipeline runs).
     */
    CICD("CI/CD");

    private final String displayName;
}
