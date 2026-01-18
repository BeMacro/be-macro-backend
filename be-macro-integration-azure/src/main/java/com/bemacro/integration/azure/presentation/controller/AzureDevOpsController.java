package com.bemacro.integration.azure.presentation.controller;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.azure.application.service.AzureDevOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for Azure DevOps integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/azure")
@RequiredArgsConstructor
public class AzureDevOpsController {

    private final AzureDevOpsService azureDevOpsService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return azureDevOpsService.testConnection(request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/organizations")
    public com.bemacro.common.model.ApiResponse<java.util.List<com.bemacro.integration.core.model.OrganizationResponse>> listOrganizations(
            @org.springframework.web.bind.annotation.RequestHeader("Authorization") String token) {
        return com.bemacro.common.model.ApiResponse.success(azureDevOpsService.listOrganizations(token));
    }

    @org.springframework.web.bind.annotation.GetMapping("/repositories")
    public com.bemacro.common.model.ApiResponse<java.util.List<com.bemacro.integration.core.model.RepositoryResponse>> listRepositories(
            @org.springframework.web.bind.annotation.RequestHeader("Authorization") String token,
            @org.springframework.web.bind.annotation.RequestParam String organization) {
        return com.bemacro.common.model.ApiResponse.success(azureDevOpsService.listRepositories(token, organization, false));
    }
}
