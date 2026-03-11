package com.bemacro.integration.scm.azure;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AzureDevOpsEndpoint {

    PROFILE("/_apis/profile/profiles/me?api-version=7.1"),
    ACCOUNTS("/_apis/accounts?api-version=7.1"),
    PROJECTS("/{organization}/_apis/projects?api-version=7.1"),
    REPOSITORIES("/{organization}/{project}/_apis/git/repositories?api-version=7.1"),
    REPO("/{organization}/{project}/_apis/git/repositories/{repositoryName}?api-version=7.1"),
    PULL_REQUESTS("/{organization}/{project}/_apis/git/repositories/{repositoryId}/pullrequests"),
    PULL_REQUEST("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}"),
    PULL_REQUEST_REVIEWERS("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}/reviewers"),
    PULL_REQUEST_THREADS("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}/threads");

    private static final String DEFAULT_BASE_URL = "https://dev.azure.com";
    private static final String PROFILE_BASE_URL = "https://app.vssps.visualstudio.com";
    private static final String ACCOUNTS_BASE_URL = "https://app.vssps.visualstudio.com";

    private final String path;

    public String toUrl(String baseUrl) {
        if (this == PROFILE || this == ACCOUNTS) {
            return PROFILE_BASE_URL + path;
        }
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    public String toUrl(String baseUrl, String organization, String project, String repositoryId) {
        return toUrl(baseUrl)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{repositoryId}", repositoryId)
                .replace("{repositoryName}", repositoryId);
    }

    public String toUrl(String baseUrl, String organization, String project, int pullRequestId) {
        return toUrl(baseUrl)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{pullRequestId}", String.valueOf(pullRequestId));
    }
}
