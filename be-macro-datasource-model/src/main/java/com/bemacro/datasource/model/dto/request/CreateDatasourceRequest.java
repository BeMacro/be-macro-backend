package com.bemacro.datasource.model.dto.request;

import com.bemacro.datasource.model.enums.SCMType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * Request DTO for creating a new datasource.
 */
@Data
public class CreateDatasourceRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotNull(message = "SCM type is required")
    private SCMType scmType;

    private String url;

    private String description;

    /**
     * Credentials as key-value pairs.
     * Required fields depend on scmType - see {@link SCMType#getRequiredFields()}.
     * 
     * Examples:
     * - GitHub/GitLab/Bitbucket: {"token": "ghp_xxx..."}
     * - Azure DevOps: {"personalAccessToken": "xxx..."}
     */
    @NotEmpty(message = "Credentials are required")
    private Map<String, String> credentials;
}
