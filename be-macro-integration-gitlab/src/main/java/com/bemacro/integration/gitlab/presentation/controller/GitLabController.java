package com.bemacro.integration.gitlab.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.VerifyRepositoryRequest;
import com.bemacro.integration.gitlab.application.service.GitLabService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST controller for GitLab integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/gitlab")
@RequiredArgsConstructor
public class GitLabController {

    private final GitLabService gitLabService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return gitLabService.testConnection(request);
    }

    @GetMapping("/groups")
    public ApiResponse<List<OrganizationResponse>> listGroups(@RequestHeader("Authorization") String token) {
        return ApiResponse.success(gitLabService.listGroups(token));
    }

    @GetMapping("/projects")
    public ApiResponse<List<RepositoryResponse>> listProjects(
            @RequestHeader("Authorization") String token,
            @RequestParam String groupId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        return ApiResponse.success(gitLabService.listProjects(token, groupId, isPersonal));
    }

    /**
     * Lists all projects accessible to the authenticated user.
     * Returns projects where user is member (max 100, sorted alphabetically).
     */
    @GetMapping("/repositories/accessible")
    public ApiResponse<List<RepositoryResponse>> listAccessibleProjects(
            @RequestHeader("Authorization") String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitLab token is required");
        }
        return ApiResponse.success(gitLabService.listAccessibleProjects(token));
    }

    /**
     * Searches all accessible projects.
     */
    @GetMapping("/repositories/accessible/search")
    public ApiResponse<List<RepositoryResponse>> searchAccessibleProjects(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false) String query) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitLab token is required");
        }
        return ApiResponse.success(gitLabService.searchAccessibleProjects(token, query));
    }

    /**
     * Verifies if the token has access to a project specified by URL.
     * Returns project details if accessible, error otherwise.
     */
    @PostMapping("/repositories/verify")
    public ApiResponse<RepositoryVerificationResponse> verifyRepository(
            @RequestHeader("Authorization") String token,
            @RequestBody VerifyRepositoryRequest request) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitLab token is required");
        }
        return ApiResponse.success(gitLabService.verifyRepository(token, request.repositoryUrl()));
    }
}
