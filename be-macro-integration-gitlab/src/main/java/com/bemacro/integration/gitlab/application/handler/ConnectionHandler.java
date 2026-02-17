package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * Handler for GitLab connection testing.
 */
@Slf4j
@Component("gitlabConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private static final String PRIVATE_TOKEN_HEADER = "PRIVATE-TOKEN";

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Test connection to GitLab with provided credentials.
     */
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        String baseUrl = request.getUrl();

        try {
            String url = GitLabEndpoint.USER.toUrl(baseUrl);
            log.debug("Fetching GitLab user from: {}", url);

            HttpHeaders headers = httpClient.createTokenHeaders(PRIVATE_TOKEN_HEADER, token);
            String response = httpClient.get(url, headers);
            JsonNode userNode = jsonParser.parse(response);

            String username = jsonParser.getString(userNode, "username");
            String name = jsonParser.getString(userNode, "name", username);

            log.info("GitLab connection successful for user: {}", username);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(username)
                    .message("Successfully connected to GitLab as " + name)
                    .build();

        } catch (Exception e) {
            log.error("GitLab connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }
}
