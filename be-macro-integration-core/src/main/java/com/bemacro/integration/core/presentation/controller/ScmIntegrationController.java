package com.bemacro.integration.core.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.core.application.service.ScmIntegrationQueryService;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.VerifyRepositoryRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Generic SCM integration endpoints.
 * Works with any SCM platform through the adapter pattern.
 */
@RestController
@RequestMapping("/api/v1/scm")
@RequiredArgsConstructor
public class ScmIntegrationController {

    private final ScmIntegrationQueryService scmIntegrationQueryService;

    @GetMapping("/datasources/{datasourceId}/organizations")
    public ApiResponse<List<OrganizationResponse>> listOrganizations(@PathVariable UUID datasourceId) {
        return ApiResponse.success(scmIntegrationQueryService.listOrganizations(datasourceId));
    }

    @GetMapping("/datasources/{datasourceId}/repositories")
    public ApiResponse<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String orgId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        return ApiResponse.success(scmIntegrationQueryService.listRepositories(datasourceId, orgId, isPersonal));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/search")
    public ApiResponse<List<RepositoryResponse>> searchRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String orgId,
            @RequestParam String query,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        return ApiResponse.success(scmIntegrationQueryService.searchRepositories(datasourceId, orgId, query, isPersonal));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible")
    public ApiResponse<List<RepositoryResponse>> listAccessibleRepositories(@PathVariable UUID datasourceId) {
        return ApiResponse.success(scmIntegrationQueryService.listAccessibleRepositories(datasourceId));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible/search")
    public ApiResponse<List<RepositoryResponse>> searchAccessibleRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String query) {
        return ApiResponse.success(scmIntegrationQueryService.searchAccessibleRepositories(datasourceId, query));
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        return ApiResponse.success(scmIntegrationQueryService.verifyRepository(datasourceId, request.repositoryUrl()));
    }
}
