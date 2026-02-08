package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.service.RuleManagementService;
import com.bemacro.bottleneck.presentation.dto.RuleOverrideResponse;
import com.bemacro.bottleneck.presentation.dto.SaveRuleOverridesRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Analysis-scoped rule overrides. No domain in path; analysisId is the implementing module's analysis entity id.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/bottleneck/analyses/{analysisId}/rule-overrides")
@RequiredArgsConstructor
public class RuleOverrideController {

    @Qualifier("bottleneckRuleManagementService")
    private final RuleManagementService ruleManagementService;

    @GetMapping
    public ResponseEntity<List<RuleOverrideResponse>> getOverrides(@PathVariable UUID analysisId) {
        log.info("GET /bottleneck/analyses/{}/rule-overrides", analysisId);
        return ResponseEntity.ok(RuleOverrideResponse.fromList(
                ruleManagementService.getOverridesForAnalysis(analysisId)));
    }

    @PutMapping
    public ResponseEntity<List<RuleOverrideResponse>> saveOverrides(
            @PathVariable UUID analysisId,
            @Valid @RequestBody SaveRuleOverridesRequest request) {
        log.info("PUT /bottleneck/analyses/{}/rule-overrides - {} items", analysisId,
                request.getOverrides() != null ? request.getOverrides().size() : 0);
        ruleManagementService.saveOverridesForAnalysis(analysisId, request.toDomainList());
        return ResponseEntity.ok(RuleOverrideResponse.fromList(
                ruleManagementService.getOverridesForAnalysis(analysisId)));
    }
}
