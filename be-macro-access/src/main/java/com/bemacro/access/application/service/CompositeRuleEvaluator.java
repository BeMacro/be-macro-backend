package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessPolicySetRepository;
import com.bemacro.access.application.port.output.AccessRuleRepository;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.domain.enums.RuleEffect;
import com.bemacro.common.enums.EntityStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class CompositeRuleEvaluator {

    private final AccessRuleRepository ruleRepository;
    private final AccessCapabilityRepository capabilityRepository;
    private final AccessPolicySetRepository policySetRepository;
    private final AstInterpreter astInterpreter;

    public Optional<AuthorizationDecision> evaluateDenyOverride(
            String capabilityKey, UUID organizationId,
            Map<String, Object> evaluationContext) {

        List<AuthorizationRule> policySets = findRelevantRules(organizationId);
        if (policySets.isEmpty()) return Optional.empty();

        List<AuthorizationRule> sortedRules = policySets.stream()
                .sorted(Comparator.comparingInt(AuthorizationRule::getPriority))
                .toList();

        boolean anyAllow = false;
        String matchedDenyRule = null;
        String matchedAllowRule = null;

        for (AuthorizationRule rule : sortedRules) {
            if (rule.getStatus() != EntityStatus.ACTIVE) continue;
            if (!capabilityKey.equals(findCapabilityKey(rule))) continue;

            boolean conditionMet = evaluateCondition(rule, evaluationContext);

            if (rule.getEffect() == RuleEffect.DENY && conditionMet) {
                matchedDenyRule = rule.getName();
                break;
            }
            if (rule.getEffect() == RuleEffect.ALLOW && conditionMet) {
                anyAllow = true;
                matchedAllowRule = rule.getName();
            }
        }

        if (matchedDenyRule != null) {
            return Optional.of(AuthorizationDecision.builder()
                    .allowed(false)
                    .matchedRuleName(matchedDenyRule)
                    .reason("Composite rule DENY matched: " + matchedDenyRule)
                    .build());
        }

        if (anyAllow) {
            return Optional.of(AuthorizationDecision.builder()
                    .allowed(true)
                    .matchedRuleName(matchedAllowRule)
                    .reason("Composite rule ALLOW matched: " + matchedAllowRule)
                    .build());
        }

        return Optional.empty();
    }

    private boolean evaluateCondition(AuthorizationRule rule, Map<String, Object> context) {
        if (rule.getConditionTree() == null || rule.getConditionTree().isBlank()) return true;
        return astInterpreter.evaluate(rule.getConditionTree(), context);
    }

    private List<AuthorizationRule> findRelevantRules(UUID organizationId) {
        if (organizationId == null) return List.of();
        try {
            List<UUID> policySetIds = policySetRepository.findByOrganizationId(organizationId).stream()
                    .map(com.bemacro.access.domain.entity.AuthorizationPolicySet::getId)
                    .toList();
            return policySetIds.stream()
                    .flatMap(psId -> ruleRepository.findActiveByPolicySetId(psId).stream())
                    .toList();
        } catch (Exception e) {
            // Fail closed: a data-access failure while loading authorization rules must NOT be
            // silently swallowed (that would ignore potential DENY rules and effectively grant
            // access). Log and rethrow so the authorization check fails with an error.
            log.error("Failed to load authorization rules for organizationId={}", organizationId, e);
            throw new RuntimeException("Failed to load authorization rules for organization " + organizationId, e);
        }
    }

    private String findCapabilityKey(AuthorizationRule rule) {
        if (rule.getCapabilityId() == null) return "";
        return capabilityRepository.findById(rule.getCapabilityId())
                .map(com.bemacro.access.domain.entity.Capability::getKey)
                .orElse("");
    }

    public boolean evaluateRoleCondition(String conditionTree, Map<String, Object> evaluationContext) {
        if (conditionTree == null || conditionTree.isBlank()) return true;
        return astInterpreter.evaluate(conditionTree, evaluationContext);
    }
}
