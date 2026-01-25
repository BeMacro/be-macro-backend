package com.bemacro.settings.infrastructure.adapter.web;

import com.bemacro.settings.application.service.RuleManagementService;
import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.infrastructure.adapter.web.dto.AnalysisRuleSelectionResponse;
import com.bemacro.settings.infrastructure.adapter.web.dto.SaveRuleSelectionsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for analysis-specific rule selections.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/rules")
@RequiredArgsConstructor
public class AnalysisRulesController {

    private final RuleManagementService ruleManagementService;

    @GetMapping
    public ResponseEntity<List<AnalysisRuleSelectionResponse>> getRuleSelections(
            @PathVariable UUID analysisId) {
        log.info("GET /development-analyses/{}/rules", analysisId);
        List<AnalysisRuleSelectionResponse> selections = ruleManagementService
                .getAnalysisRuleSelections(analysisId)
                .stream()
                .map(AnalysisRuleSelectionResponse::from)
                .toList();
        return ResponseEntity.ok(selections);
    }

    @PutMapping
    public ResponseEntity<List<AnalysisRuleSelectionResponse>> saveRuleSelections(
            @PathVariable UUID analysisId,
            @Valid @RequestBody SaveRuleSelectionsRequest request) {
        log.info("PUT /development-analyses/{}/rules - {} selections", 
                analysisId, request.getSelections().size());
        
        List<AnalysisRuleSelection> entities = request.getSelections().stream()
                .map(s -> s.toEntity(analysisId))
                .toList();
        
        List<AnalysisRuleSelectionResponse> saved = ruleManagementService
                .saveAnalysisRuleSelections(analysisId, entities)
                .stream()
                .map(AnalysisRuleSelectionResponse::from)
                .toList();
        
        return ResponseEntity.ok(saved);
    }

    @PostMapping("/initialize")
    public ResponseEntity<List<AnalysisRuleSelectionResponse>> initializeDefaults(
            @PathVariable UUID analysisId) {
        log.info("POST /development-analyses/{}/rules/initialize", analysisId);
        List<AnalysisRuleSelectionResponse> selections = ruleManagementService
                .initializeDefaultRuleSelections(analysisId)
                .stream()
                .map(AnalysisRuleSelectionResponse::from)
                .toList();
        return ResponseEntity.ok(selections);
    }
}
