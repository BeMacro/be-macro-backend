package com.bemacro.access.application.port.input;

import com.bemacro.access.domain.entity.AuthorizationDecision;

import java.util.Set;
import java.util.UUID;

public interface AuthorizationService {

    AuthorizationDecision check(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType);

    void require(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType);

    AuthorizationDecision simulate(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType);

    Set<String> myPermissions(UUID userId, UUID organizationId);
}
