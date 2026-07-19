package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.request.SaveRuleOverridesRequest;
import com.bemacro.bottleneck.application.dto.response.RuleOverrideResponse;
import com.bemacro.bottleneck.application.service.RuleApiService;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Analysis-scoped rule overrides.
 * Tüm iş mantığı ve mapping {@link RuleApiService} içinde; controller sadece delegasyon.
 */
@RestController
@RequestMapping("/api/v1/bottleneck/analyses/{analysisId}/rule-overrides")
@RequiredArgsConstructor
public class RuleOverrideController {

    private final RuleApiService ruleApiService;

    @GetMapping
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<RuleOverrideResponse>> getOverrides(@PathVariable UUID analysisId) {
        return ApiResponse.success(ruleApiService.getOverrides(analysisId));
    }

    @PutMapping
    @RequirePermission("bottleneck.manage")
    public ApiResponse<List<RuleOverrideResponse>> saveOverrides(
            @PathVariable UUID analysisId,
            @Valid @RequestBody SaveRuleOverridesRequest request) {
        return ApiResponse.success(ruleApiService.saveOverrides(analysisId, request));
    }
}