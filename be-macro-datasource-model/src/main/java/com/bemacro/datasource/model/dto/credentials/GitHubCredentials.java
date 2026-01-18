package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * GitHub credentials using Personal Access Token or Fine-grained Token.
 * 
 * Authenticates via Bearer token in Authorization header.
 * 
 * @see <a href=
 *      "https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/managing-your-personal-access-tokens">GitHub
 *      PAT docs</a>
 */
@Data
public class GitHubCredentials implements DatasourceCredentials {

    /**
     * GitHub Personal Access Token (classic) or Fine-grained Token.
     * Create at: Settings → Developer settings → Personal access tokens
     * Required scopes: repo (for private repos), read:user
     */
    @NotBlank(message = "Personal Access Token is required for GitHub")
    private String token;
}
