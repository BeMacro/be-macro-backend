package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Supported Source Code Management (SCM) types.
 * Each SCM type defines its required credential fields, optional fields, token field key, and default URL.
 */
@Getter
@RequiredArgsConstructor
public enum SCMType {
    
    /**
     * GitHub - Uses Personal Access Token (PAT) or Fine-grained Token.
     * Cloud URL: https://api.github.com
     * Enterprise: https://{hostname}/api/v3
     * @see <a href="https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/managing-your-personal-access-tokens">GitHub PAT docs</a>
     */
    GITHUB(
        "GitHub",
        CredentialField.TOKEN,
        List.of(CredentialField.TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://api.github.com",
        true,
        false
    ),

    /**
     * GitLab - Uses Personal Access Token with PRIVATE-TOKEN header.
     * Cloud URL: https://gitlab.com
     * Self-hosted: https://{hostname}
     * @see <a href="https://docs.gitlab.com/ee/user/profile/personal_access_tokens.html">GitLab PAT docs</a>
     */
    GITLAB(
        "GitLab",
        CredentialField.TOKEN,
        List.of(CredentialField.TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://gitlab.com",
        true,
        false
    ),

    /**
     * Bitbucket Cloud - Uses Username + App Password for API access.
     * Cloud URL: https://api.bitbucket.org
     * Server: https://{hostname}
     * @see <a href="https://support.atlassian.com/bitbucket-cloud/docs/app-passwords/">Bitbucket App Passwords</a>
     */
    BITBUCKET(
        "Bitbucket",
        CredentialField.APP_PASSWORD,
        List.of(CredentialField.USERNAME, CredentialField.APP_PASSWORD),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://api.bitbucket.org",
        true,
        false
    ),

    /**
     * Azure DevOps - Uses Personal Access Token with Basic Auth.
     * Cloud URL: https://dev.azure.com/{organization}
     * Server: https://{hostname}/{collection}
     * @see <a href="https://learn.microsoft.com/en-us/azure/devops/organizations/accounts/use-personal-access-tokens-to-authenticate">Azure DevOps PAT docs</a>
     */
    AZURE_DEVOPS(
        "Azure DevOps",
        CredentialField.PERSONAL_ACCESS_TOKEN,
        List.of(CredentialField.ORGANIZATION, CredentialField.PERSONAL_ACCESS_TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://dev.azure.com",
        true,
        false
    ),

    /**
     * Jira (Atlassian) - Specification/board integration.
     * Uses instance URL + API token. Token is sent as Basic Auth: Base64(email:api_token).
     * Request URL is required (no default). Cloud: https://your-domain.atlassian.net
     * @see <a href="https://support.atlassian.com/atlassian-account/docs/manage-api-tokens/">Atlassian API tokens</a>
     */
    JIRA(
        "Jira",
        CredentialField.TOKEN,
        List.of(CredentialField.TOKEN),
        List.of(CredentialField.URL),
        "",
        false,
        true
    );

    private final String displayName;
    private final CredentialField tokenField;
    private final List<CredentialField> requiredFields;
    private final List<CredentialField> optionalFields;
    private final String defaultUrl;
    private final boolean supportsCloud;
    /** When true, create/update request must provide a non-blank URL (e.g. Jira instance URL). */
    private final boolean requiresRequestUrl;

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
     * Includes both required and optional fields with full metadata.
     * 
     * @return list of field definitions with key, displayName, required, secure, and placeholder
     */
    public List<Map<String, Object>> getCredentialSchema() {
        List<Map<String, Object>> schema = new java.util.ArrayList<>();
        
        // Add required fields first
        for (CredentialField field : requiredFields) {
            schema.add(Map.of(
                    "key", field.getKey(),
                    "displayName", field.getDisplayName(),
                    "required", true,
                    "secure", field.isSecure(),
                    "placeholder", field.getPlaceholder()
            ));
        }
        
        // Add optional fields
        for (CredentialField field : optionalFields) {
            schema.add(Map.of(
                    "key", field.getKey(),
                    "displayName", field.getDisplayName(),
                    "required", false,
                    "secure", field.isSecure(),
                    "placeholder", field.getPlaceholder()
            ));
        }
        
        return schema;
    }

    /**
     * Get the effective URL for API calls.
     * Uses custom URL from credentials if provided, otherwise returns default.
     * 
     * @param credentials the credentials map
     * @return the effective URL
     */
    public String getEffectiveUrl(Map<String, String> credentials) {
        if (credentials != null) {
            String customUrl = credentials.get(CredentialField.URL.getKey());
            if (customUrl != null && !customUrl.isBlank()) {
                return customUrl;
            }
        }
        return defaultUrl;
    }

    /**
     * Check if using self-hosted instance.
     * 
     * @param credentials the credentials map
     * @return true if using custom URL (self-hosted), false if using cloud
     */
    public boolean isSelfHosted(Map<String, String> credentials) {
        if (credentials == null) {
            return false;
        }
        String customUrl = credentials.get(CredentialField.URL.getKey());
        return customUrl != null && !customUrl.isBlank() && !customUrl.equals(defaultUrl);
    }

    /**
     * Get all credential fields (required + optional).
     * 
     * @return list of all credential fields
     */
    public List<CredentialField> getAllFields() {
        List<CredentialField> all = new java.util.ArrayList<>(requiredFields);
        all.addAll(optionalFields);
        return all;
    }
}
