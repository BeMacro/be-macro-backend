package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.presentation.dto.RuleSelectionResponse;
import com.bemacro.bottleneck.presentation.dto.SaveRuleSelectionsRequest;
import com.bemacro.bottleneck.presentation.service.RuleApiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<List<RuleSelectionResponse>> getRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        return ResponseEntity.ok(ruleApiService.getRuleSelections(scopeType, scopeId));
    }

    @PutMapping
    public ResponseEntity<List<RuleSelectionResponse>> saveRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId,
            @Valid @RequestBody SaveRuleSelectionsRequest request) {
        return ResponseEntity.ok(ruleApiService.saveRuleSelections(scopeType, scopeId, request));
    }

    @PostMapping("/initialize")
    public ResponseEntity<List<RuleSelectionResponse>> initializeDefaults(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        return ResponseEntity.ok(ruleApiService.initializeDefaultRuleSelections(scopeType, scopeId));
    }
}
