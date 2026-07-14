package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.request.CreateCompositeRuleRequest;
import com.bemacro.bottleneck.application.dto.request.SaveRuleOverridesRequest;
import com.bemacro.bottleneck.application.dto.request.SaveRuleSelectionsRequest;
import com.bemacro.bottleneck.application.dto.request.UpdateAtomicRuleRequest;
import com.bemacro.bottleneck.application.dto.response.AtomicRuleResponse;
import com.bemacro.bottleneck.application.dto.response.CompositeRuleResponse;
import com.bemacro.bottleneck.application.dto.response.RuleOverrideResponse;
import com.bemacro.bottleneck.application.dto.response.RuleSelectionResponse;
import com.bemacro.bottleneck.application.port.input.CreatedByProvider;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Facade: rule API isteklerini yönetir, entity↔DTO dönüşümü ve request açma burada.
 * Controller sadece bu servisi çağırır; iş mantığı ve mapping burada.
 */
@Service
public class RuleApiService {

    private final RuleManagementService ruleManagementService;
    private final CreatedByProvider createdByProvider;

    public RuleApiService(
            @Qualifier("bottleneckRuleManagementService") RuleManagementService ruleManagementService,
            @Qualifier("defaultCreatedByProvider") CreatedByProvider createdByProvider) {
        this.ruleManagementService = ruleManagementService;
        this.createdByProvider = createdByProvider;
    }

    // ============ ATOMIC RULES ============

    public List<AtomicRuleResponse> listAtomicRules() {
        return listAtomicRules(null);
    }

    public List<AtomicRuleResponse> listAtomicRules(String domain) {
        return ruleManagementService.listAtomicRules(domain).stream()
                .map(AtomicRuleResponse::from)
                .toList();
    }

    public AtomicRuleResponse getAtomicRule(UUID id) {
        return AtomicRuleResponse.from(ruleManagementService.getAtomicRuleById(id));
    }

    public AtomicRuleResponse updateAtomicRule(UUID id, UpdateAtomicRuleRequest request) {
        return AtomicRuleResponse.from(ruleManagementService.updateAtomicRuleThresholds(
                id,
                request.getDefaultValue(),
                request.getWarningThreshold(),
                request.getCriticalThreshold(),
                request.getEnabledByDefault(),
                request.getAllowOverride()));
    }

    // ============ COMPOSITE RULES ============

    public List<CompositeRuleResponse> listCompositeRules() {
        return ruleManagementService.listCompositeRules().stream()
                .map(CompositeRuleResponse::from)
                .toList();
    }

    public CompositeRuleResponse getCompositeRule(UUID id) {
        return CompositeRuleResponse.from(ruleManagementService.getCompositeRuleById(id));
    }

    public CompositeRuleResponse createCompositeRule(CreateCompositeRuleRequest request) {
        String createdBy = createdByProvider.getCreatedBy();
        CompositeRule rule = ruleManagementService.createCompositeRule(request.toEntity(createdBy));
        return CompositeRuleResponse.from(rule);
    }

    public CompositeRuleResponse updateCompositeRule(UUID id, CreateCompositeRuleRequest request) {
        String createdBy = createdByProvider.getCreatedBy();
        CompositeRule rule = ruleManagementService.updateCompositeRule(id, request.toEntity(createdBy));
        return CompositeRuleResponse.from(rule);
    }

    public void deleteCompositeRule(UUID id) {
        ruleManagementService.deleteCompositeRule(id);
    }

    // ============ RULE SELECTIONS ============

    public List<RuleSelectionResponse> getRuleSelections(String scopeType, UUID scopeId) {
        return ruleManagementService.getRuleSelections(scopeType, scopeId).stream()
                .map(RuleSelectionResponse::from)
                .toList();
    }

    public List<RuleSelectionResponse> saveRuleSelections(String scopeType, UUID scopeId,
                                                          SaveRuleSelectionsRequest request) {
        List<RuleSelection> entities = request.getSelections().stream()
                .map(s -> s.toEntity(scopeType, scopeId))
                .toList();
        List<RuleSelection> saved = ruleManagementService.saveRuleSelections(scopeType, scopeId, entities);
        return saved.stream().map(RuleSelectionResponse::from).toList();
    }

    public List<RuleSelectionResponse> initializeDefaultRuleSelections(String scopeType, UUID scopeId) {
        return ruleManagementService.initializeDefaultRuleSelections(scopeType, scopeId).stream()
                .map(RuleSelectionResponse::from)
                .toList();
    }

    // ============ RULE OVERRIDES ============

    public List<RuleOverrideResponse> getOverrides(UUID analysisId) {
        return RuleOverrideResponse.fromList(ruleManagementService.getOverridesForAnalysis(analysisId));
    }

    public List<RuleOverrideResponse> saveOverrides(UUID analysisId, SaveRuleOverridesRequest request) {
        ruleManagementService.saveOverridesForAnalysis(analysisId, request.toDomainList());
        return RuleOverrideResponse.fromList(ruleManagementService.getOverridesForAnalysis(analysisId));
    }
}