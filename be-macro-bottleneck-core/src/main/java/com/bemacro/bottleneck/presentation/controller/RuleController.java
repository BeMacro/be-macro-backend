package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.service.RuleManagementService;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.presentation.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for atomic and composite rules.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/bottleneck/rules")
@RequiredArgsConstructor
public class RuleController {

    @Qualifier("bottleneckRuleManagementService")
    private final RuleManagementService ruleManagementService;

    // ============ ATOMIC RULES ============

    /**
     * List atomic rules. Domain is optional (filter); when omitted, all rules are returned.
     */
    @GetMapping("/atomic")
    public ResponseEntity<List<AtomicRuleResponse>> getAtomicRules(
            @RequestParam(value = "domain", required = false) String domain) {
        log.info("GET /bottleneck/rules/atomic?domain={}", domain);
        List<AtomicRuleResponse> rules = (domain != null && !domain.isBlank()
                ? ruleManagementService.getAtomicRulesByDomain(domain)
                : ruleManagementService.listRules())
                .stream()
                .map(AtomicRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> getAtomicRule(@PathVariable UUID id) {
        log.info("GET /bottleneck/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.getAtomicRuleById(id)));
    }

    @PutMapping("/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> updateAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        log.info("PUT /bottleneck/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.updateAtomicRuleThresholds(
                        id,
                        request.getDefaultValue(),
                        request.getWarningThreshold(),
                        request.getCriticalThreshold(),
                        request.getEnabledByDefault(),
                        request.getAllowOverride())));
    }

    // ============ COMPOSITE RULES ============

    /**
     * List composite rules. Domain is optional (filter); when omitted, all rules are returned.
     */
    @GetMapping("/composite")
    public ResponseEntity<List<CompositeRuleResponse>> getCompositeRules(
            @RequestParam(value = "domain", required = false) String domain) {
        log.info("GET /bottleneck/rules/composite?domain={}", domain);
        List<CompositeRuleResponse> rules = (domain != null && !domain.isBlank()
                ? ruleManagementService.getCompositeRulesByDomain(domain)
                : ruleManagementService.listCompositeRules())
                .stream()
                .map(CompositeRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> getCompositeRule(@PathVariable UUID id) {
        log.info("GET /bottleneck/rules/composite/{}", id);
        return ResponseEntity.ok(CompositeRuleResponse.from(
                ruleManagementService.getCompositeRuleById(id)));
    }

    @PostMapping("/composite")
    public ResponseEntity<CompositeRuleResponse> createCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("POST /bottleneck/rules/composite - name: {}", request.getName());
        CompositeRule rule = ruleManagementService.createCompositeRule(
                request.toEntity("system"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CompositeRuleResponse.from(rule));
    }

    @PutMapping("/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> updateCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("PUT /bottleneck/rules/composite/{}", id);
        CompositeRule rule = ruleManagementService.updateCompositeRule(
                id, request.toEntity("system"));
        return ResponseEntity.ok(CompositeRuleResponse.from(rule));
    }

    @DeleteMapping("/composite/{id}")
    public ResponseEntity<Void> deleteCompositeRule(@PathVariable UUID id) {
        log.info("DELETE /bottleneck/rules/composite/{}", id);
        ruleManagementService.deleteCompositeRule(id);
        return ResponseEntity.noContent().build();
    }
}
