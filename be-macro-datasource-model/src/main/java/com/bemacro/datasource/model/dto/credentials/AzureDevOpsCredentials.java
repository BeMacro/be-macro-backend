package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Azure DevOps credentials using Personal Access Token (PAT).
 * 
 * Authenticates via Basic Auth with empty username and PAT as password.
 * For service-to-service integration, consider using Service Principals with
 * Microsoft Entra ID.
 * 
 * @see <a href=
 *      "https://learn.microsoft.com/en-us/azure/devops/organizations/accounts/use-personal-access-tokens-to-authenticate">Azure
 *      DevOps PAT docs</a>
 */
@Data
public class AzureDevOpsCredentials implements DatasourceCredentials {

    /**
     * Azure DevOps Personal Access Token.
     * Create at: User Settings → Personal access tokens
     * Required scopes: Code (Read), Project and Team (Read)
     */
    @NotBlank(message = "Personal Access Token (PAT) is required for Azure DevOps")
    private String personalAccessToken;
}
