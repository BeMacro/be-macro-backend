package com.bemacro.integration.gitlab.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.gitlab.application.service.GitLabService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * GitLab-specific endpoints. Generic SCM operations use /api/v1/scm/*.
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
        String token = requireToken(datasourceId);
        return ApiResponse.success(gitLabService.listGroups(token));
    }

    @GetMapping("/datasources/{datasourceId}/projects")
    public ApiResponse<List<RepositoryResponse>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam String groupId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        String token = requireToken(datasourceId);
        return ApiResponse.success(gitLabService.listProjects(token, groupId, isPersonal));
    }

    private String requireToken(UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found");
        }
        return token;
    }
}
