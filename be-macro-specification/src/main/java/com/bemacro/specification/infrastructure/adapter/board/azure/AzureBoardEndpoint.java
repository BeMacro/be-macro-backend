package com.bemacro.specification.infrastructure.adapter.board.azure;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AzureBoardEndpoint {

    PROFILE("https://app.vssps.visualstudio.com/_apis/profile/profiles/me?api-version=7.1"),
    PROJECTS("https://dev.azure.com/{organization}/_apis/projects?api-version=7.1"),
    BOARDS("https://dev.azure.com/{organization}/{project}/_apis/work/boards?api-version=7.1"),
    BOARD_COLUMNS("https://dev.azure.com/{organization}/{project}/_apis/work/boards/{boardName}?api-version=7.1"),
    TEAMS("https://dev.azure.com/{organization}/_apis/projects/{project}/teams?api-version=7.1"),
    ITERATIONS("https://dev.azure.com/{organization}/{project}/{team}/_apis/work/teamsettings/iterations?api-version=7.1"),
    AREA_PATHS("https://dev.azure.com/{organization}/{project}/_apis/wit/classificationnodes/Areas?$depth=10&api-version=7.1"),
    WIQL("https://dev.azure.com/{organization}/{project}/_apis/wit/wiql?api-version=7.1"),
    WORK_ITEMS_BATCH("https://dev.azure.com/{organization}/{project}/_apis/wit/workitemsbatch?api-version=7.1");

    private final String template;

    public String toUrl(String organization) {
        return template.replace("{organization}", organization);
    }

    public String toUrl(String organization, String project) {
        return template
                .replace("{organization}", organization)
                .replace("{project}", project);
    }

    /**
     * Replaces organization, project, and an extra placeholder ({boardName} or {team}).
     */
    public String toUrl(String organization, String project, String extra) {
        return template
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{boardName}", extra)
                .replace("{team}", extra);
    }
}