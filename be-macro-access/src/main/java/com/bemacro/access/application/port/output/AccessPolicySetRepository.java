package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.AuthorizationPolicySet;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessPolicySetRepository {

    AuthorizationPolicySet save(AuthorizationPolicySet policySet);

    Optional<AuthorizationPolicySet> findById(UUID id);

    List<AuthorizationPolicySet> findByOrganizationId(UUID organizationId);

    void deleteById(UUID id);
}
