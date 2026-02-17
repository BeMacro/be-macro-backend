package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Handler for GitHub connection testing.
 */
@Slf4j
@Component("githubConnectionHandler")
@RequiredArgsConstructor
public class ConnectionHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Test connection to GitHub with provided credentials.
     */
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        String baseUrl = request.getUrl();

        try {
            String url = GitHubEndpoint.USER.toUrl(baseUrl);
            log.debug("Fetching GitHub user from: {}", url);
            String response = httpClient.get(url, token);
            JsonNode userNode = jsonParser.parse(response);

            String login = jsonParser.getString(userNode, "login");
            String name = jsonParser.getString(userNode, "name", login);

            log.info("GitHub connection successful for user: {}", login);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(login)
                    .message("Successfully connected to GitHub as " + name)
                    .build();

        } catch (Exception e) {
            log.error("GitHub connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }
}
