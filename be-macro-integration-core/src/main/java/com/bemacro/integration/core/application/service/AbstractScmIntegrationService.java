package com.bemacro.integration.core.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.application.port.output.IntegrationScmPort;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.TokenValidationResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Base class for SCM integration services using Template Method pattern.
 * Consolidates common logic for GitHub, GitLab, Bitbucket, and Azure DevOps.
 */
@Slf4j
public abstract class AbstractScmIntegrationService implements IntegrationScmPort {

    protected final IntegrationHttpClient httpClient;
    protected final JsonResponseParser jsonParser;

    protected AbstractScmIntegrationService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser) {
        this.httpClient = httpClient;
        this.jsonParser = jsonParser;
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            HttpHeaders headers = createAuthHeaders(token);
            String response = httpClient.get(getUserEndpoint(), headers);
            return parseTokenValidationResponse(jsonParser.parse(response));
        } catch (Exception e) {
            log.error("Token validation failed for {}", getPlatformName(), e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token) {
        TokenValidationResponse validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return doListOrganizations(token, validation);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        List<RepositoryResponse> allRepos = new ArrayList<>();
        try {
            for (OrganizationResponse org : listOrganizations(token)) {
                try {
                    allRepos.addAll(listRepositories(token, org.id(), false));
                } catch (Exception e) {
                    log.warn("Failed to fetch repos for {} org {}", getPlatformName(), org.id(), e);
                }
            }
        } catch (Exception e) {
            log.error("Failed to list repos for {}", getPlatformName(), e);
        }
        return allRepos;
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        if (query == null || query.isBlank()) {
            return listAccessibleRepositories(token);
        }
        String lowerQuery = query.toLowerCase();
        return listAccessibleRepositories(token).stream()
                .filter(repo -> matchesSearchQuery(repo, lowerQuery))
                .collect(Collectors.toList());
    }

    protected TestConnectionResponse handleTestConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("{} circuit breaker triggered", getPlatformName(), t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, getPlatformName() + " service unavailable");
    }

    protected boolean matchesSearchQuery(RepositoryResponse repo, String lowerQuery) {
        return (repo.name() != null && repo.name().toLowerCase().contains(lowerQuery)) ||
               (repo.fullName() != null && repo.fullName().toLowerCase().contains(lowerQuery));
    }

    protected abstract String getPlatformName();
    protected abstract HttpHeaders createAuthHeaders(String token);
    protected abstract String getUserEndpoint();
    protected abstract TokenValidationResponse parseTokenValidationResponse(JsonNode root);
    protected abstract List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation);
}
