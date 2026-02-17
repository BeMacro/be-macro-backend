package com.bemacro.integration.azure.scm.application.handler;

import com.bemacro.integration.azure.scm.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Component("azureScmConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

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

    private HttpHeaders createPatAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
