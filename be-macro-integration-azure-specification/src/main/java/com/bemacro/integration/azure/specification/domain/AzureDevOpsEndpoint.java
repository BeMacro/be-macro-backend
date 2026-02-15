package com.bemacro.integration.azure.specification.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Azure DevOps API endpoints used by Specification (boards, work items, iterations).
 */
@Getter
@RequiredArgsConstructor
public enum AzureDevOpsEndpoint {

    PROFILE("/_apis/profile/profiles/me?api-version=7.1"),
    BOARDS("/{organization}/{project}/_apis/work/boards?api-version=7.1"),
    BOARD("/{organization}/{project}/_apis/work/boards/{boardId}?api-version=7.1"),
    BOARD_COLUMNS("/{organization}/{project}/_apis/work/boards/{boardId}/columns?api-version=7.1"),
    WORK_ITEM("/{organization}/{project}/_apis/wit/workitems/{workItemId}?api-version=7.1"),
    WORK_ITEMS_BATCH("/{organization}/{project}/_apis/wit/workitemsbatch?api-version=7.1"),
    WORK_ITEM_TYPES("/{organization}/{project}/_apis/wit/workitemtypes?api-version=7.1"),
    WIQL("/{organization}/{project}/_apis/wit/wiql?api-version=7.1"),
    ITERATIONS("/{organization}/{project}/_apis/work/teamsettings/iterations?api-version=7.1"),
    ITERATION("/{organization}/{project}/_apis/work/teamsettings/iterations/{iterationId}?api-version=7.1"),
    ITERATION_WORK_ITEMS("/{organization}/{project}/_apis/work/teamsettings/iterations/{iterationId}/workitems?api-version=7.1"),

    // Project and Team endpoints
    PROJECTS("/{organization}/_apis/projects?$top=100&api-version=7.1"),
    TEAMS("/{organization}/_apis/projects/{project}/teams?$top=100&api-version=7.1"),
    TEAM("/{organization}/_apis/projects/{project}/teams/{teamId}?api-version=7.1"),

    // Area Path endpoint
    AREA_PATHS("/{organization}/{project}/_apis/wit/classificationnodes/Areas?$depth=10&api-version=7.1");

    private static final String DEFAULT_BASE_URL = "https://dev.azure.com";
    private static final String PROFILE_BASE_URL = "https://app.vssps.visualstudio.com";

    private final String path;

    public String toUrl(String baseUrl) {
        if (this == PROFILE) {
            return PROFILE_BASE_URL + path;
        }
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    public String toUrl(String baseUrl, String organization, String project) {
        return toUrl(baseUrl)
                .replace("{organization}", organization)
                .replace("{project}", project);
    }

    public String toUrl(String baseUrl, String organization, String project, String boardId) {
        return toUrl(baseUrl, organization, project).replace("{boardId}", boardId);
    }

    public String toUrlWithIteration(String baseUrl, String organization, String project, String iterationId) {
        return toUrl(baseUrl, organization, project).replace("{iterationId}", iterationId);
    }

    public String toUrlWithTeam(String baseUrl, String organization, String project, String teamId) {
        return toUrl(baseUrl, organization, project).replace("{teamId}", teamId);
    }
}
