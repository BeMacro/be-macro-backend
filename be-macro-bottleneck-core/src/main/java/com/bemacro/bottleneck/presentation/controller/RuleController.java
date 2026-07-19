package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.request.CreateCompositeRuleRequest;
import com.bemacro.bottleneck.application.dto.request.UpdateAtomicRuleRequest;
import com.bemacro.bottleneck.application.dto.response.AtomicRuleResponse;
import com.bemacro.bottleneck.application.dto.response.CompositeRuleResponse;
import com.bemacro.bottleneck.application.service.RuleApiService;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for atomic and composite rules.
 * Tüm iş mantığı ve mapping {@link RuleApiService} içinde; controller sadece delegasyon.
 */
@RestController("bottleneckRuleController")
@RequestMapping("/api/v1/bottleneck/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleApiService ruleApiService;

    @GetMapping("/atomic")
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<AtomicRuleResponse>> getAtomicRules(
            @RequestParam(required = false) String domain) {
        return ApiResponse.success(ruleApiService.listAtomicRules(domain));
    }

    @GetMapping("/atomic/{id}")
    @RequirePermission("bottleneck.view")
    public ApiResponse<AtomicRuleResponse> getAtomicRule(@PathVariable UUID id) {
        return ApiResponse.success(ruleApiService.getAtomicRule(id));
    }

    @PutMapping("/atomic/{id}")
    @RequirePermission("bottleneck.manage")
    public ApiResponse<AtomicRuleResponse> updateAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        return ApiResponse.success(ruleApiService.updateAtomicRule(id, request));
    }

    @GetMapping("/composite")
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<CompositeRuleResponse>> getCompositeRules() {
        return ApiResponse.success(ruleApiService.listCompositeRules());
    }

    @GetMapping("/composite/{id}")
    @RequirePermission("bottleneck.view")
    public ApiResponse<CompositeRuleResponse> getCompositeRule(@PathVariable UUID id) {
        return ApiResponse.success(ruleApiService.getCompositeRule(id));
    }

    @PostMapping("/composite")
    @RequirePermission("bottleneck.composite_rule.create")
    public ResponseEntity<ApiResponse<CompositeRuleResponse>> createCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        return new ResponseEntity<>(ApiResponse.success(ruleApiService.createCompositeRule(request)), HttpStatus.CREATED);
    }

    @PutMapping("/composite/{id}")
    @RequirePermission("bottleneck.composite_rule.update")
    public ApiResponse<CompositeRuleResponse> updateCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        return ApiResponse.success(ruleApiService.updateCompositeRule(id, request));
    }

    @DeleteMapping("/composite/{id}")
    @RequirePermission("bottleneck.composite_rule.delete")
    public ResponseEntity<Void> deleteCompositeRule(@PathVariable UUID id) {
        ruleApiService.deleteCompositeRule(id);
        return ResponseEntity.noContent().build();
    }
}
