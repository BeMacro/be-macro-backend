package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.presentation.dto.*;
import com.bemacro.bottleneck.presentation.service.RuleApiService;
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
@RestController
@RequestMapping("/api/v1/bottleneck/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleApiService ruleApiService;

    @GetMapping("/atomic")
    public ResponseEntity<List<AtomicRuleResponse>> getAtomicRules(
            @RequestParam(required = false) String domain) {
        return ResponseEntity.ok(ruleApiService.listAtomicRules(domain));
    }

    @GetMapping("/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> getAtomicRule(@PathVariable UUID id) {
        return ResponseEntity.ok(ruleApiService.getAtomicRule(id));
    }

    @PutMapping("/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> updateAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        return ResponseEntity.ok(ruleApiService.updateAtomicRule(id, request));
    }

    @GetMapping("/composite")
    public ResponseEntity<List<CompositeRuleResponse>> getCompositeRules() {
        return ResponseEntity.ok(ruleApiService.listCompositeRules());
    }

    @GetMapping("/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> getCompositeRule(@PathVariable UUID id) {
        return ResponseEntity.ok(ruleApiService.getCompositeRule(id));
    }

    @PostMapping("/composite")
    public ResponseEntity<CompositeRuleResponse> createCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ruleApiService.createCompositeRule(request));
    }

    @PutMapping("/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> updateCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        return ResponseEntity.ok(ruleApiService.updateCompositeRule(id, request));
    }

    @DeleteMapping("/composite/{id}")
    public ResponseEntity<Void> deleteCompositeRule(@PathVariable UUID id) {
        ruleApiService.deleteCompositeRule(id);
        return ResponseEntity.noContent().build();
    }
}
