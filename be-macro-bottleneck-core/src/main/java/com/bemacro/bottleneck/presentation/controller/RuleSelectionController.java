package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.service.RuleManagementService;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.presentation.dto.RuleSelectionResponse;
import com.bemacro.bottleneck.presentation.dto.SaveRuleSelectionsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for scope-specific rule selections.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/bottleneck/scopes/{scopeType}/{scopeId}/rules")
@RequiredArgsConstructor
public class RuleSelectionController {

    @Qualifier("bottleneckRuleManagementService")
    private final RuleManagementService ruleManagementService;

    @GetMapping
    public ResponseEntity<List<RuleSelectionResponse>> getRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        log.info("GET /bottleneck/scopes/{}/{}/rules", scopeType, scopeId);
        List<RuleSelectionResponse> selections = ruleManagementService
                .getRuleSelections(scopeType, scopeId)
                .stream()
                .map(RuleSelectionResponse::from)
                .toList();
        return ResponseEntity.ok(selections);
    }

    @PutMapping
    public ResponseEntity<List<RuleSelectionResponse>> saveRuleSelections(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId,
            @Valid @RequestBody SaveRuleSelectionsRequest request) {
        log.info("PUT /bottleneck/scopes/{}/{}/rules - {} selections",
                scopeType, scopeId, request.getSelections().size());

        List<RuleSelection> entities = request.getSelections().stream()
                .map(s -> s.toEntity(scopeType, scopeId))
                .toList();

        List<RuleSelectionResponse> saved = ruleManagementService
                .saveRuleSelections(scopeType, scopeId, entities)
                .stream()
                .map(RuleSelectionResponse::from)
                .toList();

        return ResponseEntity.ok(saved);
    }

    @PostMapping("/initialize")
    public ResponseEntity<List<RuleSelectionResponse>> initializeDefaults(
            @PathVariable String scopeType,
            @PathVariable UUID scopeId) {
        log.info("POST /bottleneck/scopes/{}/{}/rules/initialize", scopeType, scopeId);
        List<RuleSelectionResponse> selections = ruleManagementService
                .initializeDefaultRuleSelections(scopeType, scopeId)
                .stream()
                .map(RuleSelectionResponse::from)
                .toList();
        return ResponseEntity.ok(selections);
    }
}
