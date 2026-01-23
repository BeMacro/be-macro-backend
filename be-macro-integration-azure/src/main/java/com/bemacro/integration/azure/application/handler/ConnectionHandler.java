package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.azure.domain.AzureDevOpsEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Handler for Azure DevOps connection testing.
 * 
 * Uses the Profile API to verify PAT tokens.
 * @see <a href="https://learn.microsoft.com/en-us/rest/api/azure/devops/profile/profiles/get">Profile API docs</a>
 */
@Slf4j
@Component("azureConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Test connection to Azure DevOps with provided credentials.
     * Uses Profile API at app.vssps.visualstudio.com to verify PAT.
     */
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String personalAccessToken = request.getCredentials().get("personalAccessToken");

        try {
            String url = AzureDevOpsEndpoint.PROFILE.toUrl(null);
            log.debug("Fetching Azure DevOps profile from: {}", url);

            HttpHeaders headers = createPatAuthHeaders(personalAccessToken);
            String response = httpClient.get(url, headers);
            JsonNode profileNode = jsonParser.parse(response);

            String displayName = jsonParser.getString(profileNode, "displayName");
            String emailAddress = jsonParser.getString(profileNode, "emailAddress", "");
            String id = jsonParser.getString(profileNode, "id");

            log.info("Azure DevOps connection successful for user: {} ({})", displayName, emailAddress);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(displayName)
                    .message("Successfully connected to Azure DevOps as " + displayName)
                    .build();

        } catch (Exception e) {
            log.error("Azure DevOps connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Create Basic auth headers for Azure DevOps.
     * Azure DevOps uses empty username with PAT as password.
     */
    private HttpHeaders createPatAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        String authHeader = "Basic " + new String(encodedAuth);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
