package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.AuthorizationRule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessRuleRepository {

    AuthorizationRule save(AuthorizationRule rule);

    Optional<AuthorizationRule> findById(UUID id);

    List<AuthorizationRule> findByPolicySetId(UUID policySetId);

    List<AuthorizationRule> findActiveByPolicySetId(UUID policySetId);

    void deleteById(UUID id);
}
