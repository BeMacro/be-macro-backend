package com.bemacro.git.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.TokenValidationResponse;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
public abstract class AbstractScmIntegrationService implements ScmIntegrationPort {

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
        // listOrganizations(token) is intentionally NOT wrapped in try/catch here:
        // an invalid/expired token surfaces as BusinessException(UNAUTHORIZED) from
        // it, and swallowing that turned auth failures into a misleading "0
        // repositories found" for the caller. Only per-organization repo listing
        // failures (partial, tolerable) are caught below.
        List<RepositoryResponse> allRepos = new ArrayList<>();
        for (OrganizationResponse org : listOrganizations(token)) {
            try {
                allRepos.addAll(listRepositories(token, org.id(), false));
            } catch (Exception e) {
                log.warn("Failed to fetch repos for {} org {}", getPlatformName(), org.id(), e);
            }
        }
        return allRepos;
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        if (StringUtils.isBlank(query)) {
            return listAccessibleRepositories(token);
        }
        String lowerQuery = query.toLowerCase();
        return listAccessibleRepositories(token).stream()
                .filter(repo -> matchesSearchQuery(repo, lowerQuery))
                .toList();
    }

    protected TestConnectionResponse handleTestConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("{} circuit breaker triggered", getPlatformName(), t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, getPlatformName() + " service unavailable", t);
    }

    protected boolean matchesSearchQuery(RepositoryResponse repo, String lowerQuery) {
        return (Objects.nonNull(repo.name()) && repo.name().toLowerCase().contains(lowerQuery)) ||
               (Objects.nonNull(repo.fullName()) && repo.fullName().toLowerCase().contains(lowerQuery));
    }

    protected abstract String getPlatformName();
    protected abstract HttpHeaders createAuthHeaders(String token);
    protected abstract String getUserEndpoint();
    protected abstract TokenValidationResponse parseTokenValidationResponse(JsonNode root);
    protected abstract List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation);
}