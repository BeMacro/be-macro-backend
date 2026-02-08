package com.bemacro.datasource.presentation.controller;

import com.bemacro.datasource.application.service.ScmIntegrationQueryService;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.VerifyRepositoryRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for SCM operations (organizations, repositories, verify) by datasource.
 * Lives in the datasource module; delegates to {@link ScmIntegrationQueryService} which
 * uses {@link com.bemacro.datasource.infrastructure.adapter.integration.IntegrationAdapterRegistry}
 * so that no platform-specific logic exists here.
 */
@RestController
@RequestMapping("/api/v1/scm")
@RequiredArgsConstructor
@Slf4j
public class ScmIntegrationController {

    private final ScmIntegrationQueryService scmIntegrationQueryService;

    @GetMapping("/datasources/{datasourceId}/organizations")
    public ResponseEntity<List<OrganizationResponse>> listOrganizations(@PathVariable UUID datasourceId) {
        try {
            log.debug("Listing organizations for datasource: {}", datasourceId);
            return ResponseEntity.ok(scmIntegrationQueryService.listOrganizations(datasourceId));
        } catch (BusinessException e) {
            log.error("Business error listing organizations for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing organizations for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list organizations: " + e.getMessage());
        }
    }

    @GetMapping("/datasources/{datasourceId}/organizations/{orgId}/repositories")
    public ResponseEntity<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @PathVariable String orgId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        try {
            log.debug("Listing repositories for datasource: {}, org: {}", datasourceId, orgId);
            return ResponseEntity.ok(scmIntegrationQueryService.listRepositories(datasourceId, orgId, isPersonal));
        } catch (BusinessException e) {
            log.error("Business error listing repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list repositories: " + e.getMessage());
        }
    }

    @GetMapping("/datasources/{datasourceId}/organizations/{orgId}/repositories/search")
    public ResponseEntity<List<RepositoryResponse>> searchRepositories(
            @PathVariable UUID datasourceId,
            @PathVariable String orgId,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        try {
            log.debug("Searching repositories for datasource: {}, org: {}, query: {}", datasourceId, orgId, query);
            return ResponseEntity.ok(scmIntegrationQueryService.searchRepositories(datasourceId, orgId, query, isPersonal));
        } catch (BusinessException e) {
            log.error("Business error searching repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error searching repositories for datasource: {}, org: {}", datasourceId, orgId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to search repositories: " + e.getMessage());
        }
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible")
    public ResponseEntity<List<RepositoryResponse>> listAccessibleRepositories(@PathVariable UUID datasourceId) {
        try {
            log.debug("Listing accessible repositories for datasource: {}", datasourceId);
            return ResponseEntity.ok(scmIntegrationQueryService.listAccessibleRepositories(datasourceId));
        } catch (BusinessException e) {
            log.error("Business error listing accessible repositories for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error listing accessible repositories for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to list accessible repositories: " + e.getMessage());
        }
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible/search")
    public ResponseEntity<List<RepositoryResponse>> searchAccessibleRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        try {
            log.debug("Searching accessible repositories for datasource: {}, query: {}", datasourceId, query);
            return ResponseEntity.ok(scmIntegrationQueryService.searchAccessibleRepositories(datasourceId, query));
        } catch (BusinessException e) {
            log.error("Business error searching accessible repositories for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error searching accessible repositories for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to search accessible repositories: " + e.getMessage());
        }
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ResponseEntity<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        try {
            log.debug("Verifying repository access for datasource: {}, url: {}", datasourceId, request.repositoryUrl());
            return ResponseEntity.ok(scmIntegrationQueryService.verifyRepository(datasourceId, request.repositoryUrl()));
        } catch (BusinessException e) {
            log.error("Business error verifying repository for datasource: {}", datasourceId, e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error verifying repository for datasource: {}", datasourceId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to verify repository: " + e.getMessage());
        }
    }
}
