package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.request.SaveRuleSelectionsRequest;
import com.bemacro.bottleneck.application.dto.response.RuleSelectionResponse;
import com.bemacro.bottleneck.application.service.RuleApiService;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for scope-specific rule selections.
 * Tüm iş mantığı ve mapping {@link RuleApiService} içinde; controller sadece delegasyon.
 */
@RestController
@RequestMapping("/api/v1/bottleneck/scopes/{scopeType}/{scopeId}/rules")
@RequiredArgsConstructor
public class RuleSelectionController {

    private final RuleApiService ruleApiService;

    @GetMapping
    public ApiResponse<List<RuleSelectionResponse>> getRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        return ApiResponse.success(ruleApiService.getRuleSelections(scopeType, scopeId));
    }

    @PutMapping
    public ApiResponse<List<RuleSelectionResponse>> saveRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId,
            @Valid @RequestBody SaveRuleSelectionsRequest request) {
        return ApiResponse.success(ruleApiService.saveRuleSelections(scopeType, scopeId, request));
    }

    @PostMapping("/initialize")
    public ApiResponse<List<RuleSelectionResponse>> initializeDefaults(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        return ApiResponse.success(ruleApiService.initializeDefaultRuleSelections(scopeType, scopeId));
    }
}