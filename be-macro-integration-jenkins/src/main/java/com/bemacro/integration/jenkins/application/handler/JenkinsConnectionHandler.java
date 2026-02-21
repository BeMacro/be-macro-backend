package com.bemacro.integration.jenkins.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.Base64;

/**
 * Handler for Jenkins connection testing and CSRF crumb retrieval.
 * Jenkins uses Basic Auth (Base64 encoded username:token) and CSRF protection via crumbs.
 */
@Slf4j
@Component("jenkinsConnectionHandler")
@RequiredArgsConstructor
public class JenkinsConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Test connection to Jenkins with provided credentials.
     *
     * @param request the test connection request containing URL and credentials
     * @return connection test result
     */
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String username = request.getCredentials().get("username");
        String token = request.getCredentials().get("token");
        String baseUrl = request.getUrl();

        try {
            HttpHeaders headers = createBasicAuthHeaders(username, token);
            String url = baseUrl + "/api/json";

            log.debug("Testing Jenkins connection at: {}", url);
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);

            String mode = jsonParser.getString(root, "mode", "unknown");
            log.info("Jenkins connection successful. Mode: {}", mode);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(username)
                    .message("Successfully connected to Jenkins (" + mode + ")")
                    .build();

        } catch (Exception e) {
            log.error("Jenkins connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Fetch CSRF crumb from Jenkins for write operations.
     * Jenkins requires a crumb token for POST/PUT/DELETE requests to prevent CSRF attacks.
     *
     * @param baseUrl  the Jenkins base URL
     * @param username the Jenkins username
     * @param token    the Jenkins API token
     * @return the crumb header name and value, or null if crumb issuer is not enabled
     */
    public CrumbData getCrumb(String baseUrl, String username, String token) {
        try {
            HttpHeaders headers = createBasicAuthHeaders(username, token);
            String url = baseUrl + "/crumbIssuer/api/json";

            log.debug("Fetching Jenkins crumb from: {}", url);
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);

            String crumbRequestField = jsonParser.getString(root, "crumbRequestField");
            String crumb = jsonParser.getString(root, "crumb");

            log.debug("Jenkins crumb retrieved: header={}", crumbRequestField);
            return new CrumbData(crumbRequestField, crumb);

        } catch (Exception e) {
            log.warn("Failed to fetch Jenkins crumb (CSRF protection may be disabled): {}", e.getMessage());
            return null;
        }
    }

    /**
     * Create HTTP headers with Basic Auth for Jenkins.
     *
     * @param username the Jenkins username
     * @param token    the Jenkins API token
     * @return HttpHeaders with Basic Auth
     */
    public HttpHeaders createBasicAuthHeaders(String username, String token) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = username + ":" + token;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        return headers;
    }

    /**
     * Represents a Jenkins CSRF crumb.
     */
    public record CrumbData(String headerName, String headerValue) {
    }
}
