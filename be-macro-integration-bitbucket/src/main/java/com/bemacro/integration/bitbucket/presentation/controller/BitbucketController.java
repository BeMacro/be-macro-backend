package com.bemacro.integration.bitbucket.presentation.controller;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for Bitbucket integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/bitbucket")
@RequiredArgsConstructor
public class BitbucketController {

    private final BitbucketService bitbucketService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return bitbucketService.testConnection(request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/workspaces")
    public com.bemacro.common.model.ApiResponse<java.util.List<com.bemacro.integration.core.model.OrganizationResponse>> listWorkspaces(
            @org.springframework.web.bind.annotation.RequestHeader("Authorization") String token) {
        return com.bemacro.common.model.ApiResponse.success(bitbucketService.listWorkspaces(token));
    }

    @org.springframework.web.bind.annotation.GetMapping("/repositories")
    public com.bemacro.common.model.ApiResponse<java.util.List<com.bemacro.integration.core.model.RepositoryResponse>> listRepositories(
            @org.springframework.web.bind.annotation.RequestHeader("Authorization") String token,
            @org.springframework.web.bind.annotation.RequestParam String workspace) {
        return com.bemacro.common.model.ApiResponse.success(bitbucketService.listRepositories(token, workspace, false));
    }
}
