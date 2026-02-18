package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.bitbucket.domain.BitbucketEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Handler for Bitbucket connection testing.
 * 
 * Supports both authentication methods:
 * 1. API Token (recommended) - Bearer token authentication
 * 2. App Password (deprecated Sept 2025) - Basic auth with username + app password
 */
@Slf4j
@Component("bitbucketConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Test connection to Bitbucket with provided credentials.
     * Automatically detects authentication method based on provided credentials.
     */
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        Map<String, String> credentials = request.getCredentials();
        String baseUrl = request.getUrl();

        try {
            String url = BitbucketEndpoint.USER.toUrl(baseUrl);
            log.debug("Fetching Bitbucket user from: {}", url);

            HttpHeaders headers = createAuthHeaders(credentials);
            String response = httpClient.get(url, headers);
            JsonNode userNode = jsonParser.parse(response);

            String displayName = jsonParser.getString(userNode, "display_name");
            String username = jsonParser.getString(userNode, "username", displayName);

            log.info("Bitbucket connection successful for user: {}", displayName);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(username)
                    .message("Successfully connected to Bitbucket as " + displayName)
                    .build();

        } catch (Exception e) {
            log.error("Bitbucket connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Create authentication headers based on available credentials.
     * Prefers API token (Bearer) over app password (Basic) when both are present.
     */
    private HttpHeaders createAuthHeaders(Map<String, String> credentials) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Prefer API token (Bearer auth) - recommended method
        String apiToken = credentials.get("token");
        if (apiToken != null && !apiToken.isBlank()) {
            log.debug("Using API token (Bearer) authentication");
            headers.setBearerAuth(apiToken);
            return headers;
        }

        // Fallback to app password (Basic auth) - deprecated Sept 2025
        String username = credentials.get("username");
        String appPassword = credentials.get("appPassword");
        if (username != null && appPassword != null) {
            log.warn("Using app password authentication - deprecated, migrate to API tokens before Sept 2025");
            String auth = username + ":" + appPassword;
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + new String(encodedAuth));
            return headers;
        }

        throw new IntegrationException(IntegrationErrorCode.INVALID_CREDENTIALS,
                "Either 'token' (API token) or 'username'+'appPassword' must be provided");
    }
}

