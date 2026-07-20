package com.bemacro.access.application.service;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.application.port.output.AccessPolicySetRepository;
import com.bemacro.access.application.port.output.AccessRuleRepository;
import com.bemacro.access.domain.entity.AuthorizationPolicySet;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.domain.enums.RuleEffect;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.common.enums.EntityStatus;
import com.bemacro.exception.Assert;
import com.bemacro.exception.UnauthorizedException;
import com.bemacro.identity.model.security.CurrentUserProvider;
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

    private static final String CAP_RULE_VIEW = "access.rule.view";
    private static final String CAP_RULE_MANAGE = "access.rule.manage";
    private static final String MODULE_TYPE = "access";

    private final AccessPolicySetRepository policySetRepository;
    private final AccessRuleRepository ruleRepository;
    private final AstValidator astValidator;
    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;

    // ==================== Policy Set ====================

    public AuthorizationPolicySet createPolicySet(UUID organizationId, String name) {
        // See RoleService.create for why this re-checks against the request's real
        // target org instead of relying solely on the @RequirePermission aspect's
        // (header/active-org-derived) scope.
        requireCapabilityInOrg(CAP_RULE_MANAGE, organizationId);
        AuthorizationPolicySet ps = new AuthorizationPolicySet();
        ps.setOrganizationId(organizationId);
        ps.setName(name);
        return policySetRepository.save(ps);
    }

    @Transactional(readOnly = true)
    public AuthorizationPolicySet findPolicySetById(UUID id) {
        AuthorizationPolicySet ps = Assert.requirePresent(policySetRepository.findById(id),
                AccessErrorCode.POLICY_SET_NOT_FOUND, "access.error.policySetNotFound");
        requireCapabilityInOrg(CAP_RULE_VIEW, ps.getOrganizationId());
        return ps;
    }

    @Transactional(readOnly = true)
    public List<AuthorizationPolicySet> findPolicySetsByOrganization(UUID organizationId) {
        return policySetRepository.findByOrganizationId(organizationId);
    }

    public void deletePolicySet(UUID id) {
        AuthorizationPolicySet ps = Assert.requirePresent(policySetRepository.findById(id),
                AccessErrorCode.POLICY_SET_NOT_FOUND, "access.error.policySetNotFound");
        requireCapabilityInOrg(CAP_RULE_MANAGE, ps.getOrganizationId());
        policySetRepository.deleteById(id);
    }

    // ==================== Rules ====================

    public AuthorizationRule createRule(UUID policySetId, String name, UUID capabilityId,
                                         String effect, int priority, String conditionTree, UUID createdBy) {
        AuthorizationPolicySet policySet = findPolicySetById(policySetId);
        requireCapabilityInOrg(CAP_RULE_MANAGE, policySet.getOrganizationId());
        astValidator.validate(conditionTree);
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
        AuthorizationRule rule = Assert.requirePresent(ruleRepository.findById(id),
                AccessErrorCode.RULE_NOT_FOUND, "access.error.ruleNotFound");
        requireCapabilityInOrg(CAP_RULE_VIEW, resolvePolicySetOrgId(rule.getPolicySetId()));
        return rule;
    }

    @Transactional(readOnly = true)
    public List<AuthorizationRule> findRulesByPolicySet(UUID policySetId) {
        return ruleRepository.findByPolicySetId(policySetId);
    }

    public AuthorizationRule publishRule(UUID ruleId, UUID publishedBy) {
        AuthorizationRule rule = findRuleById(ruleId);
        requireCapabilityInOrg(CAP_RULE_MANAGE, resolvePolicySetOrgId(rule.getPolicySetId()));
        rule.setStatus(EntityStatus.ACTIVE);
        rule.setPublishedBy(publishedBy);
        rule.setPublishedAt(Instant.now());
        return ruleRepository.save(rule);
    }

    public AuthorizationRule rollbackRule(UUID ruleId) {
        AuthorizationRule rule = findRuleById(ruleId);
        requireCapabilityInOrg(CAP_RULE_MANAGE, resolvePolicySetOrgId(rule.getPolicySetId()));
        rule.setStatus(EntityStatus.INACTIVE);
        return ruleRepository.save(rule);
    }

    public void deleteRule(UUID id) {
        AuthorizationRule rule = findRuleById(id);
        requireCapabilityInOrg(CAP_RULE_MANAGE, resolvePolicySetOrgId(rule.getPolicySetId()));
        ruleRepository.deleteById(id);
    }

    private UUID resolvePolicySetOrgId(UUID policySetId) {
        return Assert.requirePresent(policySetRepository.findById(policySetId),
                AccessErrorCode.POLICY_SET_NOT_FOUND, "access.error.policySetNotFound").getOrganizationId();
    }

    private void requireCapabilityInOrg(String capabilityKey, UUID organizationId) {
        UUID userId = currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("error.authenticationRequired"))
                .getId();
        authorizationService.require(capabilityKey, userId, organizationId, null, MODULE_TYPE);
    }
}
