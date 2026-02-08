package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.presentation.dto.RuleOverrideResponse;
import com.bemacro.bottleneck.presentation.dto.SaveRuleOverridesRequest;
import com.bemacro.bottleneck.presentation.service.RuleApiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<List<RuleOverrideResponse>> getOverrides(@PathVariable UUID analysisId) {
        return ResponseEntity.ok(ruleApiService.getOverrides(analysisId));
    }

    @PutMapping
    public ResponseEntity<List<RuleOverrideResponse>> saveOverrides(
            @PathVariable UUID analysisId,
            @Valid @RequestBody SaveRuleOverridesRequest request) {
        return ResponseEntity.ok(ruleApiService.saveOverrides(analysisId, request));
    }
}
