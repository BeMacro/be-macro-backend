package com.bemacro.integration.core.application.service;

import com.bemacro.integration.core.application.port.output.IntegrationCicdPort;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;

import java.util.List;

/**
 * Base class for CI/CD integration services using Template Method pattern.
 * Consolidates common logic for GitHub Actions, GitLab CI, Azure Pipelines, etc.
 */
@Slf4j
public abstract class AbstractCicdIntegrationService implements IntegrationCicdPort {

    protected final IntegrationHttpClient httpClient;
    protected final JsonResponseParser jsonParser;

    protected AbstractCicdIntegrationService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser) {
        this.httpClient = httpClient;
        this.jsonParser = jsonParser;
    }

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        try {
            String token = extractToken(request);
            HttpHeaders headers = createAuthHeaders(token);
            String url = getTestConnectionEndpoint(request.getUrl());
            httpClient.get(url, headers);
            return TestConnectionResponse.builder()
                    .connected(true)
                    .message(getPlatformName() + " connection successful")
                    .build();
        } catch (Exception e) {
            log.error("{} connection test failed", getPlatformName(), e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message(getPlatformName() + " connection failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Extracts the primary token/credential from the request's credentials map.
     * Subclasses can override for custom credential extraction (e.g., Jenkins basic auth).
     */
    protected String extractToken(TestConnectionRequest request) {
        if (request.getCredentials() == null || request.getCredentials().isEmpty()) {
            return null;
        }
        // Try common credential keys in order
        for (String key : List.of("token", "personalAccessToken", "appPassword")) {
            String value = request.getCredentials().get(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        // Return first non-null value as fallback
        return request.getCredentials().values().stream()
                .filter(v -> v != null && !v.isBlank())
                .findFirst()
                .orElse(null);
    }

    protected abstract String getPlatformName();

    protected abstract HttpHeaders createAuthHeaders(String token);

    protected abstract String getTestConnectionEndpoint(String baseUrl);
}
