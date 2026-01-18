package com.bemacro.integration.gitlab.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.gitlab.application.handler.ConnectionHandler;
import com.bemacro.integration.gitlab.application.handler.GroupHandler;
import com.bemacro.integration.gitlab.application.handler.ProjectHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * GitLab integration service.
 * Registered as "gitlab" for IntegrationAdapterRegistry.
 */
@Service("gitlab")
@RequiredArgsConstructor
@Slf4j
public class GitLabService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;
    private final GroupHandler groupHandler;
    private final ProjectHandler projectHandler;
    private final com.bemacro.integration.core.http.IntegrationHttpClient httpClient;
    private final com.bemacro.integration.core.parser.JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "gitlab", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitLab connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public List<OrganizationResponse> listGroups(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return groupHandler.listGroups(token, validation.username(), validation.username());
    }

    public List<RepositoryResponse> listProjects(String token, String groupId, boolean isPersonal) {
        return projectHandler.listProjects(token, groupId, isPersonal);
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("PRIVATE-TOKEN", token);
            String url = com.bemacro.integration.gitlab.domain.GitLabEndpoint.USER.toUrl(null);

            String response = httpClient.get(url, headers);
            com.fasterxml.jackson.databind.JsonNode root = jsonParser.parse(response);

            return TokenValidationResponse.success(
                    root.get("username").asText(),
                    root.get("name").asText(),
                    jsonParser.getString(root, "email"), // Might be null
                    jsonParser.getString(root, "avatar_url"));
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("GitLab circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "GitLab service is temporarily unavailable");
    }
}
