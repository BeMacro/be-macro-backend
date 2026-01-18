package com.bemacro.integration.gitlab.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * GitLab API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum GitLabEndpoint {

    USER("/api/v4/user");

    private static final String DEFAULT_BASE_URL = "https://gitlab.com";

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }
}
