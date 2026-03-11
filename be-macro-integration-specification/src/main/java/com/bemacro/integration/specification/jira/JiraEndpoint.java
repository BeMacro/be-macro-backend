package com.bemacro.integration.specification.jira;

import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum JiraEndpoint {

    MYSELF("/rest/api/3/myself"),
    PROJECTS("/rest/api/3/project/search"),
    BOARDS("/rest/agile/1.0/board"),
    BOARD_CONFIGURATION("/rest/agile/1.0/board/{boardId}/configuration"),
    BOARD_SPRINTS("/rest/agile/1.0/board/{boardId}/sprint"),
    STATUSES("/rest/api/3/status"),
    SEARCH_ISSUES("/rest/api/3/search/jql");

    private final String path;

    public String toUrl(String baseUrl) {
        String normalizedBase = IntegrationParseUtils.normalizeBaseUrl(baseUrl);
        if (normalizedBase == null) {
            return path;
        }
        return normalizedBase + path;
    }

    public String toUrl(String baseUrl, String boardId) {
        return toUrl(baseUrl).replace("{boardId}", boardId);
    }
}
