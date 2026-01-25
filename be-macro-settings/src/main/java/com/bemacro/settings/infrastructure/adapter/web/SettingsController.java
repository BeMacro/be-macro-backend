package com.bemacro.settings.infrastructure.adapter.web;

import com.bemacro.settings.application.service.RuleManagementService;
import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.entity.CompositeRule;
import com.bemacro.settings.domain.valueobject.MetricType;
import com.bemacro.settings.infrastructure.adapter.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for settings management.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final RuleManagementService ruleManagementService;

    // ============ ATOMIC RULES ============

    @GetMapping("/rules/atomic")
    public ResponseEntity<List<AtomicRuleResponse>> getAllAtomicRules() {
        log.info("GET /settings/rules/atomic");
        List<AtomicRuleResponse> rules = ruleManagementService.getAllAtomicRules()
                .stream()
                .map(AtomicRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> getAtomicRule(@PathVariable UUID id) {
        log.info("GET /settings/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.getAtomicRuleById(id)));
    }

    @PutMapping("/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> updateAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        log.info("PUT /settings/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.updateAtomicRuleThresholds(
                        id,
                        request.getDefaultValue(),
                        request.getWarningThreshold(),
                        request.getCriticalThreshold(),
                        request.getEnabledByDefault())));
    }

    // ============ COMPOSITE RULES ============

    @GetMapping("/rules/composite")
    public ResponseEntity<List<CompositeRuleResponse>> getAllCompositeRules() {
        log.info("GET /settings/rules/composite");
        List<CompositeRuleResponse> rules = ruleManagementService.getAllCompositeRules()
                .stream()
                .map(CompositeRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> getCompositeRule(@PathVariable UUID id) {
        log.info("GET /settings/rules/composite/{}", id);
        return ResponseEntity.ok(CompositeRuleResponse.from(
                ruleManagementService.getCompositeRuleById(id)));
    }

    @PostMapping("/rules/composite")
    public ResponseEntity<CompositeRuleResponse> createCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("POST /settings/rules/composite - name: {}", request.getName());
        CompositeRule rule = ruleManagementService.createCompositeRule(
                request.toEntity("system")); // TODO: Get from auth context
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CompositeRuleResponse.from(rule));
    }

    @PutMapping("/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> updateCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("PUT /settings/rules/composite/{}", id);
        CompositeRule rule = ruleManagementService.updateCompositeRule(
                id, request.toEntity("system"));
        return ResponseEntity.ok(CompositeRuleResponse.from(rule));
    }

    @DeleteMapping("/rules/composite/{id}")
    public ResponseEntity<Void> deleteCompositeRule(@PathVariable UUID id) {
        log.info("DELETE /settings/rules/composite/{}", id);
        ruleManagementService.deleteCompositeRule(id);
        return ResponseEntity.noContent().build();
    }

    // ============ METRIC TYPES ============

    @GetMapping("/metrics")
    public ResponseEntity<List<MetricTypeInfo>> getMetricTypes() {
        log.info("GET /settings/metrics");
        List<MetricTypeInfo> metrics = Arrays.stream(MetricType.values())
                .map(m -> MetricTypeInfo.builder()
                        .code(m.name())
                        .displayName(m.getDisplayName())
                        .description(m.getDescription())
                        .isPrMetric(m.isPrMetric())
                        .isCommitMetric(m.isCommitMetric())
                        .build())
                .toList();
        return ResponseEntity.ok(metrics);
    }

    @lombok.Data
    @lombok.Builder
    public static class MetricTypeInfo {
        private String code;
        private String displayName;
        private String description;
        private boolean isPrMetric;
        private boolean isCommitMetric;
    }
}
