package com.bemacro.datasource.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.IntegrationPolicyService;
import com.bemacro.datasource.model.dto.response.TokenPolicyDto;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * SCM integration metadata: token policies (required scopes, token creation URL) per type.
 * Used by the UI to build "How to get this" links and permission hints.
 */
@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
public class IntegrationPolicyController {

    private final IntegrationPolicyService integrationPolicyService;

    @GetMapping("/integration-policies")
    @RequirePermission("datasource.view")
    public ApiResponse<Map<String, TokenPolicyDto>> getIntegrationPolicies() {
        Map<String, TokenPolicyDto> policies = integrationPolicyService.getPoliciesByScmType();
        return ApiResponse.success(policies);
    }
}
