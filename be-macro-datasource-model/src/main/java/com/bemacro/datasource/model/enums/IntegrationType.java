package com.bemacro.datasource.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Supported Integration types (SCM, AI, etc.).
 * Each integration type defines its required credential fields, optional fields, token field key, and default URL.
 */
@Getter
@RequiredArgsConstructor
public enum IntegrationType {
    
    /**
     * GitHub - Uses Personal Access Token (PAT) or Fine-grained Token.
     * Cloud URL: https://api.github.com
     * Enterprise: https://{hostname}/api/v3
     */
    GITHUB(
        "GitHub", 
        CredentialField.TOKEN, 
        List.of(CredentialField.TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://api.github.com",
        true
    ),
    
    /**
     * GitLab - Uses Personal Access Token with PRIVATE-TOKEN header.
     * Cloud URL: https://gitlab.com
     * Self-hosted: https://{hostname}
     */
    GITLAB(
        "GitLab", 
        CredentialField.TOKEN, 
        List.of(CredentialField.TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://gitlab.com",
        true
    ),
    
    /**
     * Bitbucket Cloud - Uses Username + App Password for API access.
     * Cloud URL: https://api.bitbucket.org
     * Server: https://{hostname}
     */
    BITBUCKET(
        "Bitbucket", 
        CredentialField.APP_PASSWORD, 
        List.of(CredentialField.USERNAME, CredentialField.APP_PASSWORD),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://api.bitbucket.org",
        true
    ),
    
    /**
     * Azure DevOps - Uses Personal Access Token with Basic Auth.
     * Cloud URL: https://dev.azure.com/{organization}
     * Server: https://{hostname}/{collection}
     */
    AZURE_DEVOPS(
        "Azure DevOps", 
        CredentialField.PERSONAL_ACCESS_TOKEN, 
        List.of(CredentialField.ORGANIZATION, CredentialField.PERSONAL_ACCESS_TOKEN),
        List.of(CredentialField.URL, CredentialField.VERSION),
        "https://dev.azure.com",
        true
    ),

    /**
     * Google Gemini - Uses API Key.
     * Cloud URL: https://generativelanguage.googleapis.com
     */
    GOOGLE_GEMINI(
            "Google Gemini",
            CredentialField.TOKEN, // Reusing TOKEN as API Key for simplicity
            List.of(CredentialField.TOKEN),
            List.of(CredentialField.URL),
            "https://generativelanguage.googleapis.com",
            true
    );

    private final String displayName;
    private final CredentialField tokenField;
    private final List<CredentialField> requiredFields;
    private final List<CredentialField> optionalFields;
    private final String defaultUrl;
    private final boolean supportsCloud;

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
