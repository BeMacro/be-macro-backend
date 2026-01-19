package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Defines the credential fields used by different SCM integrations.
 * Each field has a key (used in Map), display name, and required flag.
 */
@Getter
@RequiredArgsConstructor
public enum CredentialField {
    
    /**
     * Standard token field used by GitHub, GitLab, Bitbucket.
     * GitHub: Personal Access Token (PAT) or Fine-grained Token
     * GitLab: Personal Access Token (PRIVATE-TOKEN header)
     * Bitbucket: API Token (Bearer authentication)
     */
    TOKEN("token", "Personal Access Token", true),
    
    /**
     * Personal Access Token field used by Azure DevOps.
     * Uses Basic Auth with empty username and PAT as password.
     */
    PERSONAL_ACCESS_TOKEN("personalAccessToken", "Personal Access Token", true),
    
    /**
     * Username field for legacy authentication (e.g., Bitbucket App Password).
     * @deprecated Most providers now use token-based auth
     */
    USERNAME("username", "Username", false),
    
    /**
     * Password/App Password field for legacy authentication.
     * @deprecated Most providers now use token-based auth
     */
    APP_PASSWORD("appPassword", "App Password", false),
    
    /**
     * URL field for providers that require explicit URL (e.g., Jira, self-hosted instances).
     */
    URL("url", "Server URL", false);

    private final String key;
    private final String displayName;
    private final boolean required;
}
