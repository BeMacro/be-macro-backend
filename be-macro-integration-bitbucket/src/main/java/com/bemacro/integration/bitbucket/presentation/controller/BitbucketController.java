package com.bemacro.integration.bitbucket.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.VerifyRepositoryRequest;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Bitbucket integration endpoints.
 * All endpoints use datasource ID; token is resolved internally.
 */
@RestController
@RequestMapping("/api/v1/integrations/bitbucket")
@RequiredArgsConstructor
public class BitbucketController {

    private final BitbucketService bitbucketService;
    private final DatasourceService datasourceService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return bitbucketService.testConnection(request);
    }

    @GetMapping("/datasources/{datasourceId}/workspaces")
    public ApiResponse<List<OrganizationResponse>> listWorkspaces(@PathVariable UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(bitbucketService.listWorkspaces(token));
    }

    @GetMapping("/datasources/{datasourceId}/repositories")
    public ApiResponse<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String workspace) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(bitbucketService.listRepositories(token, workspace, false));
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(bitbucketService.verifyRepository(token, request.repositoryUrl()));
    }

    private void validateToken(String token, UUID datasourceId) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found for datasource");
        }
    }
}
