package com.bemacro.integration.azure.scm.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.azure.scm.application.service.AzureDevOpsScmService;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.VerifyRepositoryRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Azure DevOps SCM endpoints.
 * All endpoints use datasource ID; token is resolved internally.
 */
@RestController
@RequestMapping("/api/v1/integrations/azure")
@RequiredArgsConstructor
public class AzureScmController {

    private final AzureDevOpsScmService azureDevOpsScmService;
    private final DatasourceService datasourceService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return azureDevOpsScmService.testConnection(request);
    }

    @GetMapping("/datasources/{datasourceId}/organizations")
    public ApiResponse<List<com.bemacro.integration.core.presentation.model.OrganizationResponse>> listOrganizations(
            @PathVariable UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(azureDevOpsScmService.listOrganizations(token));
    }

    @GetMapping("/datasources/{datasourceId}/repositories")
    public ApiResponse<List<com.bemacro.integration.core.presentation.model.RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String organization) {
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(azureDevOpsScmService.listRepositories(token, organization, false));
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(azureDevOpsScmService.verifyRepository(token, request.repositoryUrl()));
    }

    private void validateToken(String token, UUID datasourceId) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found for datasource");
        }
    }
}
