package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * GitLab credentials using Personal Access Token.
 * 
 * Authenticates via PRIVATE-TOKEN header.
 * 
 * @see <a href=
 *      "https://docs.gitlab.com/ee/user/profile/personal_access_tokens.html">GitLab
 *      PAT docs</a>
 */
@Data
public class GitLabCredentials implements DatasourceCredentials {

    /**
     * GitLab Personal Access Token.
     * Create at: User Settings → Access Tokens
     * Required scopes: read_api, read_user
     */
    @NotBlank(message = "Personal Access Token is required for GitLab")
    private String token;
}
