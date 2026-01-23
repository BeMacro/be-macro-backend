package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Defines the credential fields used by different SCM integrations.
 * Each field has a key (used in Map), display name, required flag, secure flag, and placeholder.
 */
@Getter
@RequiredArgsConstructor
public enum CredentialField {
    
    /**
     * Standard token field used by GitHub, GitLab.
     * GitHub: Personal Access Token (PAT) or Fine-grained Token
     * GitLab: Personal Access Token (PRIVATE-TOKEN header)
     */
    TOKEN("token", "Personal Access Token", true, true, "ghp_xxxx or glpat-xxxx"),
    
    /**
     * Personal Access Token field used by Azure DevOps.
     * Uses Basic Auth with empty username and PAT as password.
     */
    PERSONAL_ACCESS_TOKEN("personalAccessToken", "Personal Access Token", true, true, "Enter your Azure DevOps PAT"),
    
    /**
     * Username field for Bitbucket authentication.
     * Required for Bitbucket Cloud with App Password.
     */
    USERNAME("username", "Username", false, false, "Your Bitbucket username"),
    
    /**
     * App Password field for Bitbucket authentication.
     * Bitbucket Cloud uses username + app password for API access.
     */
    APP_PASSWORD("appPassword", "App Password", true, true, "Your Bitbucket App Password"),
    
    /**
     * Organization field for Azure DevOps.
     * Required to identify the Azure DevOps organization.
     */
    ORGANIZATION("organization", "Organization", true, false, "Your Azure DevOps organization name"),
    
    /**
     * URL field for self-hosted instances (GitHub Enterprise, GitLab self-hosted).
     * Optional for cloud versions, required for self-hosted.
     */
    URL("url", "Server URL", false, false, "https://github.com or https://gitlab.example.com"),
    
    /**
     * Version field to identify API version or instance type.
     */
    VERSION("version", "API Version", false, false, "cloud or enterprise");

    private final String key;
    private final String displayName;
    private final boolean required;
    private final boolean secure;
    private final String placeholder;
}
