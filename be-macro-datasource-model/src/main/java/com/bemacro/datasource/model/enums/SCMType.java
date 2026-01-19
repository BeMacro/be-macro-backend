package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Supported Source Code Management (SCM) types.
 * Each SCM type defines its required credential fields and token field key.
 */
@Getter
@RequiredArgsConstructor
public enum SCMType {
    
    /**
     * GitHub - Uses Personal Access Token (PAT) or Fine-grained Token.
     * @see <a href="https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/managing-your-personal-access-tokens">GitHub PAT docs</a>
     */
    GITHUB("GitHub", CredentialField.TOKEN, List.of(CredentialField.TOKEN)),
    
    /**
     * GitLab - Uses Personal Access Token with PRIVATE-TOKEN header.
     * @see <a href="https://docs.gitlab.com/ee/user/profile/personal_access_tokens.html">GitLab PAT docs</a>
     */
    GITLAB("GitLab", CredentialField.TOKEN, List.of(CredentialField.TOKEN)),
    
    /**
     * Bitbucket Cloud - Uses API Token (recommended) or App Password (deprecated).
     * @see <a href="https://support.atlassian.com/bitbucket-cloud/docs/api-tokens/">Bitbucket API Tokens</a>
     */
    BITBUCKET("Bitbucket", CredentialField.TOKEN, List.of(CredentialField.TOKEN)),
    
    /**
     * Azure DevOps - Uses Personal Access Token with Basic Auth.
     * @see <a href="https://learn.microsoft.com/en-us/azure/devops/organizations/accounts/use-personal-access-tokens-to-authenticate">Azure DevOps PAT docs</a>
     */
    AZURE_DEVOPS("Azure DevOps", CredentialField.PERSONAL_ACCESS_TOKEN, List.of(CredentialField.PERSONAL_ACCESS_TOKEN));

    private final String displayName;
    private final CredentialField tokenField;
    private final List<CredentialField> requiredFields;

    /**
     * Get the token value from credentials map.
     * 
     * @param credentials the credentials map
     * @return the token value, or null if not found
     */
    public String extractToken(Map<String, String> credentials) {
        if (credentials == null) {
            return null;
        }
        return credentials.get(tokenField.getKey());
    }

    /**
     * Validate that all required fields are present in credentials.
     * 
     * @param credentials the credentials map to validate
     * @return list of missing field names, empty if all required fields are present
     */
    public List<String> validateCredentials(Map<String, String> credentials) {
        if (credentials == null) {
            return requiredFields.stream()
                    .map(CredentialField::getDisplayName)
                    .collect(Collectors.toList());
        }
        
        return requiredFields.stream()
                .filter(field -> {
                    String value = credentials.get(field.getKey());
                    return value == null || value.isBlank();
                })
                .map(CredentialField::getDisplayName)
                .collect(Collectors.toList());
    }

    /**
     * Check if credentials are valid (all required fields present and non-blank).
     * 
     * @param credentials the credentials map to validate
     * @return true if valid, false otherwise
     */
    public boolean isValidCredentials(Map<String, String> credentials) {
        return validateCredentials(credentials).isEmpty();
    }

    /**
     * Get credential field metadata for UI rendering.
     * 
     * @return list of field definitions with key, displayName, and required flag
     */
    public List<Map<String, Object>> getCredentialSchema() {
        return requiredFields.stream()
                .map(field -> Map.<String, Object>of(
                        "key", field.getKey(),
                        "displayName", field.getDisplayName(),
                        "required", field.isRequired()
                ))
                .collect(Collectors.toList());
    }
}
