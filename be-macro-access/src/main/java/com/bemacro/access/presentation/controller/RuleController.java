package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.service.RuleService;
import com.bemacro.access.domain.entity.AuthorizationPolicySet;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.presentation.dto.PolicySetResponse;
import com.bemacro.access.presentation.dto.RuleResponse;
import com.bemacro.access.presentation.request.CreatePolicySetRequest;
import com.bemacro.access.presentation.request.CreateRuleRequest;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.presentation.annotation.Audited;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController("accessRuleController")
@RequestMapping("/api/v1/access/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;

    // ==================== Policy Sets ====================

    @PostMapping("/policy-sets")
    @RequirePermission("access.rule.manage")
    public ResponseEntity<ApiResponse<PolicySetResponse>> createPolicySet(@Valid @RequestBody CreatePolicySetRequest request) {
        AuthorizationPolicySet ps = ruleService.createPolicySet(request.organizationId(), request.name());
        return new ResponseEntity<>(ApiResponse.success(toPolicySetResponse(ps)), HttpStatus.CREATED);
    }

    @GetMapping("/policy-sets/{id}")
    @RequirePermission("access.rule.view")
    public ApiResponse<PolicySetResponse> getPolicySet(@PathVariable UUID id) {
        return ApiResponse.success(toPolicySetResponse(ruleService.findPolicySetById(id)));
    }

    @GetMapping("/policy-sets")
    @RequirePermission("access.rule.view")
    public ApiResponse<List<PolicySetResponse>> getPolicySets(@RequestParam UUID organizationId) {
        return ApiResponse.success(ruleService.findPolicySetsByOrganization(organizationId).stream()
                .map(this::toPolicySetResponse).toList());
    }

    @DeleteMapping("/policy-sets/{id}")
    @RequirePermission("access.rule.manage")
    public ResponseEntity<Void> deletePolicySet(@PathVariable UUID id) {
        ruleService.deletePolicySet(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== Rules ====================

    @PostMapping
    @RequirePermission("access.rule.manage")
    @Audited(action = "RULE_CREATE", targetType = "AUTHORIZATION_RULE")
    public ResponseEntity<ApiResponse<RuleResponse>> createRule(@Valid @RequestBody CreateRuleRequest request) {
        AuthorizationRule rule = ruleService.createRule(
                request.policySetId(), request.name(), request.capabilityId(),
                request.effect(), request.priority(), request.conditionTree(), request.createdBy());
        return new ResponseEntity<>(ApiResponse.success(toRuleResponse(rule)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("access.rule.view")
    public ApiResponse<RuleResponse> getRule(@PathVariable UUID id) {
        return ApiResponse.success(toRuleResponse(ruleService.findRuleById(id)));
    }

    @GetMapping("/policy-set/{policySetId}")
    @RequirePermission("access.rule.view")
    public ApiResponse<List<RuleResponse>> getRulesByPolicySet(@PathVariable UUID policySetId) {
        return ApiResponse.success(ruleService.findRulesByPolicySet(policySetId).stream()
                .map(this::toRuleResponse).toList());
    }

    @PostMapping("/{id}/publish")
    @RequirePermission("access.rule.manage")
    @Audited(action = "RULE_PUBLISH", targetType = "AUTHORIZATION_RULE")
    public ApiResponse<RuleResponse> publishRule(@PathVariable UUID id, @RequestParam UUID publishedBy) {
        return ApiResponse.success(toRuleResponse(ruleService.publishRule(id, publishedBy)));
    }

    @PostMapping("/{id}/rollback")
    @RequirePermission("access.rule.manage")
    @Audited(action = "RULE_ROLLBACK", targetType = "AUTHORIZATION_RULE")
    public ApiResponse<RuleResponse> rollbackRule(@PathVariable UUID id) {
        return ApiResponse.success(toRuleResponse(ruleService.rollbackRule(id)));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("access.rule.manage")
    @Audited(action = "RULE_DELETE", targetType = "AUTHORIZATION_RULE")
    public ResponseEntity<Void> deleteRule(@PathVariable UUID id) {
        ruleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }

    private PolicySetResponse toPolicySetResponse(AuthorizationPolicySet ps) {
        return new PolicySetResponse(ps.getId(), ps.getOrganizationId(), ps.getName(),
                ps.getCombiningAlgorithm(), ps.getStatus().name());
    }

    private RuleResponse toRuleResponse(AuthorizationRule rule) {
        return new RuleResponse(rule.getId(), rule.getPolicySetId(), rule.getName(),
                rule.getCapabilityId(), rule.getEffect().name(), rule.getPriority(),
                rule.getConditionTree(), rule.getStatus().name(), rule.getVersion());
    }
}
