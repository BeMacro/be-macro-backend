package com.bemacro.integration.azure.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Azure DevOps API endpoints.
 * 
 * Note: Profile API uses a different base URL (app.vssps.visualstudio.com)
 * than the main Azure DevOps API (dev.azure.com).
 */
@Getter
@RequiredArgsConstructor
public enum AzureDevOpsEndpoint {

    /**
     * Get current user profile.
     * Base URL: https://app.vssps.visualstudio.com
     * @see <a href="https://learn.microsoft.com/en-us/rest/api/azure/devops/profile/profiles/get">Profile API docs</a>
     */
    PROFILE("/_apis/profile/profiles/me?api-version=7.1");

    /**
     * Default base URL for Azure DevOps Profile API.
     * Different from main API (dev.azure.com).
     */
    private static final String DEFAULT_BASE_URL = "https://app.vssps.visualstudio.com";

    private final String path;

    public String toUrl(String baseUrl) {
        // For profile endpoint, always use vssps URL regardless of input
        // This is because profile API has its own domain
        String base = DEFAULT_BASE_URL;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    /**
     * Get the default base URL for Azure DevOps Profile API.
     */
    public static String getProfileApiBaseUrl() {
        return DEFAULT_BASE_URL;
    }
}
