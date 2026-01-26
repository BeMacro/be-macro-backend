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
 * REST controller for development analysis settings.
 * Part of the Development bounded context within Settings.
 * 
 * New endpoints: /api/v1/settings/development/...
 * Legacy endpoints: /api/v1/settings/rules/... (deprecated, will be removed)
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final RuleManagementService ruleManagementService;

    // ============ DEVELOPMENT ATOMIC RULES (New Endpoints) ============

    @GetMapping("/development/rules/atomic")
    public ResponseEntity<List<AtomicRuleResponse>> getDevelopmentAtomicRules() {
        log.info("GET /settings/development/rules/atomic");
        List<AtomicRuleResponse> rules = ruleManagementService.getAllAtomicRules()
                .stream()
                .map(AtomicRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/development/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> getDevelopmentAtomicRule(@PathVariable UUID id) {
        log.info("GET /settings/development/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.getAtomicRuleById(id)));
    }

    @PutMapping("/development/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> updateDevelopmentAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        log.info("PUT /settings/development/rules/atomic/{}", id);
        return ResponseEntity.ok(AtomicRuleResponse.from(
                ruleManagementService.updateAtomicRuleThresholds(
                        id,
                        request.getDefaultValue(),
                        request.getWarningThreshold(),
                        request.getCriticalThreshold(),
                        request.getEnabledByDefault(),
                        request.getAllowOverride())));
    }

    // ============ DEVELOPMENT COMPOSITE RULES (New Endpoints) ============

    @GetMapping("/development/rules/composite")
    public ResponseEntity<List<CompositeRuleResponse>> getDevelopmentCompositeRules() {
        log.info("GET /settings/development/rules/composite");
        List<CompositeRuleResponse> rules = ruleManagementService.getAllCompositeRules()
                .stream()
                .map(CompositeRuleResponse::from)
                .toList();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/development/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> getDevelopmentCompositeRule(@PathVariable UUID id) {
        log.info("GET /settings/development/rules/composite/{}", id);
        return ResponseEntity.ok(CompositeRuleResponse.from(
                ruleManagementService.getCompositeRuleById(id)));
    }

    @PostMapping("/development/rules/composite")
    public ResponseEntity<CompositeRuleResponse> createDevelopmentCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("POST /settings/development/rules/composite - name: {}", request.getName());
        CompositeRule rule = ruleManagementService.createCompositeRule(
                request.toEntity("system")); // TODO: Get from auth context
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CompositeRuleResponse.from(rule));
    }

    @PutMapping("/development/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> updateDevelopmentCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.info("PUT /settings/development/rules/composite/{}", id);
        CompositeRule rule = ruleManagementService.updateCompositeRule(
                id, request.toEntity("system"));
        return ResponseEntity.ok(CompositeRuleResponse.from(rule));
    }

    @DeleteMapping("/development/rules/composite/{id}")
    public ResponseEntity<Void> deleteDevelopmentCompositeRule(@PathVariable UUID id) {
        log.info("DELETE /settings/development/rules/composite/{}", id);
        ruleManagementService.deleteCompositeRule(id);
        return ResponseEntity.noContent().build();
    }

    // ============ DEVELOPMENT METRICS (New Endpoint) ============

    @GetMapping("/development/metrics")
    public ResponseEntity<List<MetricTypeInfo>> getDevelopmentMetricTypes() {
        log.info("GET /settings/development/metrics");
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

    // ============ LEGACY ENDPOINTS (Deprecated - for backward compatibility)
    // ============

    @Deprecated
    @GetMapping("/rules/atomic")
    public ResponseEntity<List<AtomicRuleResponse>> getAllAtomicRules() {
        log.warn("DEPRECATED: Use /settings/development/rules/atomic instead");
        return getDevelopmentAtomicRules();
    }

    @Deprecated
    @GetMapping("/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> getAtomicRule(@PathVariable UUID id) {
        log.warn("DEPRECATED: Use /settings/development/rules/atomic/{} instead", id);
        return getDevelopmentAtomicRule(id);
    }

    @Deprecated
    @PutMapping("/rules/atomic/{id}")
    public ResponseEntity<AtomicRuleResponse> updateAtomicRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAtomicRuleRequest request) {
        log.warn("DEPRECATED: Use /settings/development/rules/atomic/{} instead", id);
        return updateDevelopmentAtomicRule(id, request);
    }

    @Deprecated
    @GetMapping("/rules/composite")
    public ResponseEntity<List<CompositeRuleResponse>> getAllCompositeRules() {
        log.warn("DEPRECATED: Use /settings/development/rules/composite instead");
        return getDevelopmentCompositeRules();
    }

    @Deprecated
    @GetMapping("/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> getCompositeRule(@PathVariable UUID id) {
        log.warn("DEPRECATED: Use /settings/development/rules/composite/{} instead", id);
        return getDevelopmentCompositeRule(id);
    }

    @Deprecated
    @PostMapping("/rules/composite")
    public ResponseEntity<CompositeRuleResponse> createCompositeRule(
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.warn("DEPRECATED: Use /settings/development/rules/composite instead");
        return createDevelopmentCompositeRule(request);
    }

    @Deprecated
    @PutMapping("/rules/composite/{id}")
    public ResponseEntity<CompositeRuleResponse> updateCompositeRule(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCompositeRuleRequest request) {
        log.warn("DEPRECATED: Use /settings/development/rules/composite/{} instead", id);
        return updateDevelopmentCompositeRule(id, request);
    }

    @Deprecated
    @DeleteMapping("/rules/composite/{id}")
    public ResponseEntity<Void> deleteCompositeRule(@PathVariable UUID id) {
        log.warn("DEPRECATED: Use /settings/development/rules/composite/{} instead", id);
        return deleteDevelopmentCompositeRule(id);
    }

    @Deprecated
    @GetMapping("/metrics")
    public ResponseEntity<List<MetricTypeInfo>> getMetricTypes() {
        log.warn("DEPRECATED: Use /settings/development/metrics instead");
        return getDevelopmentMetricTypes();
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
