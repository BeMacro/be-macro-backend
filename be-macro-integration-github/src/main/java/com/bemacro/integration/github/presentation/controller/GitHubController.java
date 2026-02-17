package com.bemacro.integration.github.presentation.controller;

import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.VerifyRepositoryRequest;
import com.bemacro.integration.github.application.service.GitHubService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST controller for GitHub integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/github")
@RequiredArgsConstructor
public class GitHubController {

    private final GitHubService gitHubService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return gitHubService.testConnection(request);
    }

    /**
     * Lists organizations for the authenticated user.
     * Returns user's personal account + all organizations they belong to.
     */
    @GetMapping("/organizations")
    public List<OrganizationResponse> listOrganizations(
            @RequestHeader("X-GitHub-Token") String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.listOrganizations(token);
    }

    /**
     * Lists repositories for an organization or user.
     * Returns first 100 repositories sorted by last updated.
     */
    @GetMapping("/organizations/{orgId}/repositories")
    public List<RepositoryResponse> listRepositories(
            @RequestHeader("X-GitHub-Token") String token,
            @PathVariable String orgId,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.listRepositories(token, orgId, isPersonal);
    }

    /**
     * Searches repositories within an organization or user account.
     * Uses GitHub Search API for flexible matching.
     */
    @GetMapping("/organizations/{orgId}/repositories/search")
    public List<RepositoryResponse> searchRepositories(
            @RequestHeader("X-GitHub-Token") String token,
            @PathVariable String orgId,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean isPersonal) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.searchRepositories(token, orgId, query, isPersonal);
    }

    /**
     * Lists all repositories accessible to the authenticated user.
     * Returns repos where user is owner, collaborator, or org member.
     * First 100 repositories sorted alphabetically.
     */
    @GetMapping("/repositories/accessible")
    public List<RepositoryResponse> listAccessibleRepositories(
            @RequestHeader("X-GitHub-Token") String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.listAccessibleRepositories(token);
    }

    /**
     * Searches all accessible repositories.
     */
    @GetMapping("/repositories/accessible/search")
    public List<RepositoryResponse> searchAccessibleRepositories(
            @RequestHeader("X-GitHub-Token") String token,
            @RequestParam(required = false) String query) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.searchAccessibleRepositories(token, query);
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * Returns repository details if accessible, error otherwise.
     */
    @PostMapping("/repositories/verify")
    public RepositoryVerificationResponse verifyRepository(
            @RequestHeader("X-GitHub-Token") String token,
            @RequestBody VerifyRepositoryRequest request) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "GitHub token is required");
        }
        return gitHubService.verifyRepository(token, request.repositoryUrl());
    }
}
