package com.bemacro.access.application.service;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthorizationServiceImpl implements AuthorizationService {

    private final AuthorizationEvaluator evaluator;

    @Override
    public AuthorizationDecision check(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType) {
        return evaluator.evaluate(capabilityKey, userId, organizationId, teamId, moduleType);
    }

    @Override
    public void require(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType) {
        AuthorizationDecision decision = evaluator.evaluate(capabilityKey, userId, organizationId, teamId, moduleType);
        if (!decision.isAllowed()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "error.accessDenied");
        }
    }

    @Override
    public AuthorizationDecision simulate(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType) {
        return evaluator.evaluate(capabilityKey, userId, organizationId, teamId, moduleType);
    }

    @Override
    public Set<String> myPermissions(UUID userId, UUID organizationId) {
        return evaluator.resolveEffectiveCapabilityKeys(userId, organizationId);
    }
}
