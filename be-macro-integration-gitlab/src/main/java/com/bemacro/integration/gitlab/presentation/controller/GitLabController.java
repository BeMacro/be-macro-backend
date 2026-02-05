package com.bemacro.integration.gitlab.presentation.controller;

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
import com.bemacro.integration.gitlab.application.service.GitLabService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for GitLab integration endpoints.
 * All endpoints use datasource ID; token is resolved internally.
 */
@RestController
@RequestMapping("/api/v1/integrations/gitlab")
@RequiredArgsConstructor
public class GitLabController {

    private final GitLabService gitLabService;
    private final DatasourceService datasourceService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return gitLabService.testConnection(request);
    }

    @GetMapping("/datasources/{datasourceId}/groups")
    public ApiResponse<List<OrganizationResponse>> listGroups(@PathVariable UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(gitLabService.listGroups(token));
    }

    @GetMapping("/datasources/{datasourceId}/projects")
    public ApiResponse<List<RepositoryResponse>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam String groupId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(gitLabService.listProjects(token, groupId, isPersonal));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible")
    public ApiResponse<List<RepositoryResponse>> listAccessibleProjects(@PathVariable UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(gitLabService.listAccessibleProjects(token));
    }

    @GetMapping("/datasources/{datasourceId}/repositories/accessible/search")
    public ApiResponse<List<RepositoryResponse>> searchAccessibleProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(gitLabService.searchAccessibleProjects(token, query));
    }

    @PostMapping("/datasources/{datasourceId}/repositories/verify")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @PathVariable UUID datasourceId,
            @RequestBody VerifyRepositoryRequest request) {
        String token = datasourceService.getToken(datasourceId);
        validateToken(token, datasourceId);
        return ApiResponse.success(gitLabService.verifyRepository(token, request.repositoryUrl()));
    }

    private void validateToken(String token, UUID datasourceId) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found for datasource");
        }
    }
}
