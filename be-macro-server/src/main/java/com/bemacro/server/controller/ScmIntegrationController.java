package com.bemacro.server.controller;

import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.IntegrationType;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.VerifyRepositoryRequest;
import com.bemacro.integration.github.application.service.GitHubService;
import com.bemacro.integration.gitlab.application.service.GitLabService;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import com.bemacro.integration.azure.application.service.AzureDevOpsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Controller for SCM integration operations.
 * Provides organization and repository listing using datasource credentials.
 * Supports multiple SCM platforms: GitHub, GitLab, Bitbucket, Azure DevOps.
 */
@RestController
@RequestMapping("/api/v1/scm")
@RequiredArgsConstructor
@Slf4j
public class ScmIntegrationController {

    private final DatasourceService datasourceService;
    private final GitHubService gitHubService;
    private final GitLabService gitLabService;
    private final BitbucketService bitbucketService;
    private final AzureDevOpsService azureDevOpsService;

    /**
     * Lists organizations for a datasource.
     * Returns user's personal account + all organizations they belong to.
     */
    @GetMapping("/datasources/{datasourceId}/organizations")
    public ResponseEntity<List<OrganizationResponse>> listOrganizations(
            @PathVariable UUID datasourceId) {
        try {
            log.debug("Listing organizations for datasource: {}", datasourceId);

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            List<OrganizationResponse> organizations = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.listOrganizations(token);
                case GITLAB -> gitLabService.listGroups(token);
                case BITBUCKET -> bitbucketService.listWorkspaces(token);
                case AZURE_DEVOPS -> azureDevOpsService.listOrganizations(token);
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "List organizations not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(organizations);
        } catch (BusinessException e) {
            log.error("Business error listing organizations for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing organizations for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list organizations: " + e.getMessage());
        }
    }

    /**
     * Lists repositories for an organization or user.
     * Returns first 100 repositories sorted by last updated.
     */
    @GetMapping("/datasources/{datasourceId}/organizations/{orgId}/repositories")
    public ResponseEntity<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @PathVariable String orgId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        try {
            log.debug("Listing repositories for datasource: {}, org: {}", datasourceId, orgId);

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            List<RepositoryResponse> repositories = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.listRepositories(token, orgId, isPersonal);
                case GITLAB -> gitLabService.listProjects(token, orgId, isPersonal);
                case BITBUCKET -> bitbucketService.listRepositories(token, orgId, isPersonal);
                case AZURE_DEVOPS -> azureDevOpsService.listRepositories(token, orgId, isPersonal);
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "List repositories not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(repositories);
        } catch (BusinessException e) {
            log.error("Business error listing repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list repositories: " + e.getMessage());
        }
    }

    /**
     * Searches repositories within an organization or user account.
     * Uses platform-specific Search API for flexible matching.
     */
    @GetMapping("/datasources/{datasourceId}/organizations/{orgId}/repositories/search")
    public ResponseEntity<List<RepositoryResponse>> searchRepositories(
            @PathVariable UUID datasourceId,
            @PathVariable String orgId,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        try {
            log.debug("Searching repositories for datasource: {}, org: {}, query: {}", datasourceId, orgId, query);

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            List<RepositoryResponse> repositories = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.searchRepositories(token, orgId, query, isPersonal);
                case GITLAB -> gitLabService.listProjects(token, orgId, isPersonal); // GitLab uses same endpoint with search param
                case BITBUCKET -> bitbucketService.listRepositories(token, orgId, isPersonal); // TODO: Add search support
                case AZURE_DEVOPS -> azureDevOpsService.listRepositories(token, orgId, isPersonal); // TODO: Add search support
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "Search repositories not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(repositories);
        } catch (BusinessException e) {
            log.error("Business error searching repositories for datasource: {}, org: {}, query: {}", datasourceId, orgId, query, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error searching repositories for datasource: {}, org: {}, query: {}", datasourceId, orgId, query, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to search repositories: " + e.getMessage());
        }
    }

    /**
     * Lists all repositories accessible to the authenticated user.
     * Only supported for GitHub and GitLab - returns 501 for other platforms.
     */
    @GetMapping("/datasources/{datasourceId}/repositories/accessible")
    public ResponseEntity<List<RepositoryResponse>> listAccessibleRepositories(
            @PathVariable UUID datasourceId) {
        try {
            log.debug("Listing accessible repositories for datasource: {}", datasourceId);

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            List<RepositoryResponse> repositories = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.listAccessibleRepositories(token);
                case GITLAB -> gitLabService.listAccessibleProjects(token);
                case BITBUCKET, AZURE_DEVOPS -> {
                    log.warn("All accessible repositories not supported for platform: {}", datasource.getIntegrationType());
                    throw new BusinessException(ErrorCode.NOT_IMPLEMENTED,
                            "All accessible repositories not supported for " + datasource.getIntegrationType() +
                            ". Please select an organization first.");
                }
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "List accessible repositories not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(repositories);
        } catch (BusinessException e) {
            log.error("Business error listing accessible repositories for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing accessible repositories for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list accessible repositories: " + e.getMessage());
        }
    }

    /**
     * Searches all accessible repositories.
     * Only supported for GitHub and GitLab.
     */
    @GetMapping("/datasources/{datasourceId}/repositories/accessible/search")
    public ResponseEntity<List<RepositoryResponse>> searchAccessibleRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        try {
            log.debug("Searching accessible repositories for datasource: {}, query: {}", datasourceId, query);

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            List<RepositoryResponse> repositories = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.searchAccessibleRepositories(token, query);
                case GITLAB -> gitLabService.searchAccessibleProjects(token, query);
                case BITBUCKET, AZURE_DEVOPS -> {
                    log.warn("Search accessible repositories not supported for platform: {}", datasource.getIntegrationType());
                    throw new BusinessException(ErrorCode.NOT_IMPLEMENTED,
                            "Search accessible repositories not supported for " + datasource.getIntegrationType());
                }
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "Search accessible repositories not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(repositories);
        } catch (BusinessException e) {
            log.error("Business error searching accessible repositories for datasource: {}, query: {}", datasourceId, query, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error searching accessible repositories for datasource: {}, query: {}", datasourceId, query, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to search accessible repositories: " + e.getMessage());
        }
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * Parses the URL to detect platform and checks access.
     */
    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ResponseEntity<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        try {
            log.debug("Verifying repository access for datasource: {}, url: {}", datasourceId, request.repositoryUrl());

            Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
            String token = datasourceService.getToken(datasourceId);
            validateToken(token, datasourceId);

            RepositoryVerificationResponse response = switch (datasource.getIntegrationType()) {
                case GITHUB -> gitHubService.verifyRepository(token, request.repositoryUrl());
                case GITLAB -> gitLabService.verifyRepository(token, request.repositoryUrl());
                case BITBUCKET -> bitbucketService.verifyRepository(token, request.repositoryUrl());
                case AZURE_DEVOPS -> azureDevOpsService.verifyRepository(token, request.repositoryUrl());
                default -> throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "Verify repository not supported for " + datasource.getIntegrationType());
            };
            return ResponseEntity.ok(response);
        } catch (BusinessException e) {
            log.error("Business error verifying repository for datasource: {}, url: {}", datasourceId, request.repositoryUrl(), e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error verifying repository for datasource: {}, url: {}", datasourceId, request.repositoryUrl(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to verify repository: " + e.getMessage());
        }
    }

    // ========================
    // Helper Methods
    // ========================

    private void validateToken(String token, UUID datasourceId) {
        if (token == null || token.isBlank()) {
            log.error("Token is null or blank for datasource: {}", datasourceId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found for datasource");
        }
    }
}
