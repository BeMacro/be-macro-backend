package com.bemacro.datasource.model.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request DTO for updating an existing datasource.
 */
@Data
@NoArgsConstructor
public class UpdateDatasourceRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    private String url;

    /**
     * Credentials as key-value pairs.
     * If provided, will replace existing credentials.
     * If null/empty, existing credentials are kept.
     * 
     * Examples:
     * - GitHub/GitLab/Bitbucket: {"token": "ghp_xxx..."}
     * - Azure DevOps: {"personalAccessToken": "xxx..."}
     */
    private Map<String, String> credentials;
}
