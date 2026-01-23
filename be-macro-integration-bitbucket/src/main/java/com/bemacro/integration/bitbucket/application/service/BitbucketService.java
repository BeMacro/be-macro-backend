package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Bitbucket integration service.
 * Registered as "bitbucket" for IntegrationAdapterRegistry.
 */
@Service("bitbucket")
@RequiredArgsConstructor
@Slf4j
public class BitbucketService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;
    private final com.bemacro.integration.bitbucket.application.handler.WorkspaceHandler workspaceHandler;
    private final com.bemacro.integration.bitbucket.application.handler.RepositoryListHandler repositoryHandler;
    private final com.bemacro.integration.core.http.IntegrationHttpClient httpClient;
    private final com.bemacro.integration.core.parser.JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "bitbucket", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Bitbucket connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public java.util.List<com.bemacro.integration.core.model.OrganizationResponse> listWorkspaces(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return workspaceHandler.listWorkspaces(token);
    }

    public java.util.List<com.bemacro.integration.core.model.RepositoryResponse> listRepositories(String token,
            String workspace, boolean isPersonal) {
        return repositoryHandler.listRepositories(token, workspace);
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * @param token Bitbucket access token
     * @param repositoryUrl Repository URL (e.g., https://bitbucket.org/workspace/repo)
     * @return Verification response with repo details if accessible
     */
    public com.bemacro.integration.core.model.RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    public com.bemacro.integration.core.model.TokenValidationResponse validateToken(String token) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            String url = com.bemacro.integration.bitbucket.domain.BitbucketEndpoint.USER.toUrl(null);

            String response = httpClient.get(url, headers);
            com.fasterxml.jackson.databind.JsonNode root = jsonParser.parse(response);

            return com.bemacro.integration.core.model.TokenValidationResponse.success(
                    jsonParser.getString(root, "username"), // Deprecated but often present, or use display_name
                    jsonParser.getString(root, "display_name"),
                    null, // Email usually separate endpoint
                    jsonParser.getString(root.path("links").path("avatar"), "href"));
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return com.bemacro.integration.core.model.TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Bitbucket circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Bitbucket service is temporarily unavailable");
    }
}
