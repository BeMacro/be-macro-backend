package com.bemacro.git.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.git.application.service.ScmIntegrationQueryService;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import com.bemacro.git.presentation.request.scm.VerifyRepositoryRequest;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/scm")
@RequiredArgsConstructor
public class ScmIntegrationController {

    private final ScmIntegrationQueryService scmIntegrationQueryService;

    @GetMapping("/datasources/{datasourceId}/organizations")
    @RequirePermission("scm.read")
    public ApiResponse<List<OrganizationResponse>> listOrganizations(@PathVariable UUID datasourceId) {
        return ApiResponse.success(scmIntegrationQueryService.listOrganizations(datasourceId));
    }

    @GetMapping("/datasources/{datasourceId}/repositories")
    @RequirePermission("scm.read")
    public ApiResponse<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String orgId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        return ApiResponse.success(scmIntegrationQueryService.listRepositories(datasourceId, orgId, isPersonal));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/search")
    @RequirePermission("scm.read")
    public ApiResponse<List<RepositoryResponse>> searchRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String orgId,
            @RequestParam String query,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        return ApiResponse.success(scmIntegrationQueryService.searchRepositories(datasourceId, orgId, query, isPersonal));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible")
    @RequirePermission("scm.read")
    public ApiResponse<List<RepositoryResponse>> listAccessibleRepositories(@PathVariable UUID datasourceId) {
        return ApiResponse.success(scmIntegrationQueryService.listAccessibleRepositories(datasourceId));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible/search")
    @RequirePermission("scm.read")
    public ApiResponse<List<RepositoryResponse>> searchAccessibleRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String query) {
        return ApiResponse.success(scmIntegrationQueryService.searchAccessibleRepositories(datasourceId, query));
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    @RequirePermission("scm.read")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @Valid @RequestBody VerifyRepositoryRequest request) {
        return ApiResponse.success(scmIntegrationQueryService.verifyRepository(datasourceId, request.repositoryUrl()));
    }
}