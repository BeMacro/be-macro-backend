package com.bemacro.integration.github.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * GitHub API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum GitHubEndpoint {

    // User
    USER("/user"),

    // Organizations
    USER_ORGS("/user/orgs"),
    ORG_REPOS("/orgs/{org}/repos"),
    USER_REPOS("/users/{username}/repos"),

    // Authenticated user's accessible repositories
    AUTHENTICATED_USER_REPOS("/user/repos"),

    // Single repository (for verification)
    REPO("/repos/{owner}/{repo}"),

    // Search
    SEARCH_REPOS("/search/repositories"),

    // Pull Requests
    PULL_REQUESTS("/repos/{owner}/{repo}/pulls"),
    PULL_REQUEST("/repos/{owner}/{repo}/pulls/{number}"),
    PULL_REQUEST_REVIEWS("/repos/{owner}/{repo}/pulls/{number}/reviews"),
    PULL_REQUEST_COMMITS("/repos/{owner}/{repo}/pulls/{number}/commits"),
    PULL_REQUEST_FILES("/repos/{owner}/{repo}/pulls/{number}/files");

    private static final String DEFAULT_BASE_URL = "https://api.github.com";

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    /**
     * Build URL with path parameters replaced.
     */
    public String toUrl(String baseUrl, String owner, String repo) {
        return toUrl(baseUrl)
                .replace("{owner}", owner)
                .replace("{repo}", repo);
    }

    /**
     * Build URL with path parameters including PR number.
     */
    public String toUrl(String baseUrl, String owner, String repo, int number) {
        return toUrl(baseUrl, owner, repo)
                .replace("{number}", String.valueOf(number));
    }
}
