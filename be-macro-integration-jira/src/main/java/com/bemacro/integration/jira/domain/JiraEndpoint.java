package com.bemacro.integration.jira.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Jira API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum JiraEndpoint {

    // Core API
    MYSELF("/rest/api/3/myself"),
    PROJECTS("/rest/api/3/project"),
    PROJECT_SEARCH("/rest/api/3/project/search"),
    SEARCH("/rest/api/3/search"), // JQL search
    
    // Agile API
    BOARDS("/rest/agile/1.0/board"),
    BOARD("/rest/agile/1.0/board/{boardId}"),
    BOARD_CONFIGURATION("/rest/agile/1.0/board/{boardId}/configuration"),
    BOARD_SPRINTS("/rest/agile/1.0/board/{boardId}/sprint"),
    BOARD_ISSUES("/rest/agile/1.0/board/{boardId}/issue"),
    SPRINT("/rest/agile/1.0/sprint/{sprintId}"),
    SPRINT_ISSUES("/rest/agile/1.0/sprint/{sprintId}/issue");

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null) ? "" : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }
}
