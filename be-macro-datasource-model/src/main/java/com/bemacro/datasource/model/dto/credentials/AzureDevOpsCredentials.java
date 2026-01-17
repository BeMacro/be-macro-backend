package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AzureDevOpsCredentials implements DatasourceCredentials {

    @NotBlank(message = "Personal Access Token (PAT) is required for Azure DevOps")
    private String personalAccessToken;
}
