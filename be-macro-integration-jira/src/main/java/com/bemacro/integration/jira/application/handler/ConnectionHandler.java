package com.bemacro.integration.jira.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.domain.JiraEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Handles connection, authentication and basic validation for Jira.
 */
@Slf4j
@Component("jiraConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        try {
            String token = request.getCredentials().get("token");
            if (token == null) {
                token = request.getCredentials().get("password");
            }
            
            if (token == null) {
                return TestConnectionResponse.builder()
                        .connected(false)
                        .message("Missing credentials (token/password)")
                        .build();
            }

            String url = JiraEndpoint.MYSELF.toUrl(request.getUrl());
            HttpHeaders headers = createHeaders(token);
            
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            
            String displayName = jsonParser.getString(root, "displayName");
            
            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(displayName)
                    .message("Successfully connected as " + displayName)
                    .build();
            
        } catch (Exception e) {
            log.error("Jira connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }
    
    public HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        // If token doesn't start with Basic/Bearer, assume it needs Basic encoding of "email:token"
        // But we don't know if the input is already encoded.
        // Simplest strategy: assume input is raw "email:api_token" and we encode it.
        
        if (token != null && !token.toLowerCase().startsWith("basic ") && !token.toLowerCase().startsWith("bearer ")) {
             String auth = Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
             headers.set("Authorization", "Basic " + auth);
        } else if (token != null) {
            headers.set("Authorization", token);
        }
        return headers;
    }
}
