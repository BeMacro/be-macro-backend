package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessPolicySetRepository;
import com.bemacro.access.application.port.output.AccessRuleRepository;
import com.bemacro.access.domain.entity.AuthorizationPolicySet;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.domain.enums.RuleEffect;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.common.enums.EntityStatus;
import com.bemacro.exception.Assert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RuleService {

    private final AccessPolicySetRepository policySetRepository;
    private final AccessRuleRepository ruleRepository;

    // ==================== Policy Set ====================

    public AuthorizationPolicySet createPolicySet(UUID organizationId, String name) {
        AuthorizationPolicySet ps = new AuthorizationPolicySet();
        ps.setOrganizationId(organizationId);
        ps.setName(name);
        return policySetRepository.save(ps);
    }

    @Transactional(readOnly = true)
    public AuthorizationPolicySet findPolicySetById(UUID id) {
        return Assert.requirePresent(policySetRepository.findById(id),
                AccessErrorCode.POLICY_SET_NOT_FOUND, "access.error.policySetNotFound");
    }

    @Transactional(readOnly = true)
    public List<AuthorizationPolicySet> findPolicySetsByOrganization(UUID organizationId) {
        return policySetRepository.findByOrganizationId(organizationId);
    }

    public void deletePolicySet(UUID id) {
        policySetRepository.deleteById(id);
    }

    // ==================== Rules ====================

    public AuthorizationRule createRule(UUID policySetId, String name, UUID capabilityId,
                                         String effect, int priority, String conditionTree, UUID createdBy) {
        findPolicySetById(policySetId);
        AuthorizationRule rule = new AuthorizationRule();
        rule.setPolicySetId(policySetId);
        rule.setName(name);
        rule.setCapabilityId(capabilityId);
        rule.setEffect(RuleEffect.valueOf(effect));
        rule.setPriority(priority);
        rule.setConditionTree(conditionTree);
        rule.setStatus(EntityStatus.DRAFT);
        rule.setCreatedBy(createdBy);
        return ruleRepository.save(rule);
    }

    @Transactional(readOnly = true)
    public AuthorizationRule findRuleById(UUID id) {
        return Assert.requirePresent(ruleRepository.findById(id),
                AccessErrorCode.RULE_NOT_FOUND, "access.error.ruleNotFound");
    }

    @Transactional(readOnly = true)
    public List<AuthorizationRule> findRulesByPolicySet(UUID policySetId) {
        return ruleRepository.findByPolicySetId(policySetId);
    }

    public AuthorizationRule publishRule(UUID ruleId, UUID publishedBy) {
        AuthorizationRule rule = findRuleById(ruleId);
        rule.setStatus(EntityStatus.ACTIVE);
        rule.setPublishedBy(publishedBy);
        rule.setPublishedAt(Instant.now());
        return ruleRepository.save(rule);
    }

    public AuthorizationRule rollbackRule(UUID ruleId) {
        AuthorizationRule rule = findRuleById(ruleId);
        rule.setStatus(EntityStatus.INACTIVE);
        return ruleRepository.save(rule);
    }

    public void deleteRule(UUID id) {
        ruleRepository.deleteById(id);
    }
}
