package com.bemacro.integration.bitbucket.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Bitbucket-specific endpoints. Generic SCM operations use /api/v1/scm/*.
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
        String token = requireToken(datasourceId);
        return ApiResponse.success(bitbucketService.listWorkspaces(token));
    }

    @GetMapping("/datasources/{datasourceId}/repositories")
    public ApiResponse<List<RepositoryResponse>> listRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam String workspace) {
        String token = requireToken(datasourceId);
        return ApiResponse.success(bitbucketService.listRepositories(token, workspace, false));
    }

    private String requireToken(UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found");
        }
        return token;
    }
}
