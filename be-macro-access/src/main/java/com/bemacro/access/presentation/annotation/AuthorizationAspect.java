package com.bemacro.access.presentation.annotation;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.presentation.context.RequestScopeContext;
import com.bemacro.exception.UnauthorizedException;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
public class AuthorizationAspect {

    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;
    private final RequestScopeContext requestScopeContext;

    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        Optional<CurrentUser> currentUserOpt = currentUserProvider.getCurrentUser();

        if (currentUserOpt.isEmpty()) {
            throw new UnauthorizedException("error.authenticationRequired");
        }

        CurrentUser currentUser = currentUserOpt.get();
        String capabilityKey = requirePermission.value();

        UUID orgId = resolveOrgId(currentUser);
        UUID teamId = resolveTeamId(currentUser);
        String moduleType = requestScopeContext.getModuleType();

        authorizationService.require(capabilityKey, currentUser.getId(), orgId, teamId, moduleType);

        return joinPoint.proceed();
    }

    private UUID resolveOrgId(CurrentUser currentUser) {
        if (requestScopeContext.hasOrganizationScope()) {
            return requestScopeContext.getOrganizationId();
        }
        return currentUser.getActiveOrganizationId();
    }

    private UUID resolveTeamId(CurrentUser currentUser) {
        if (requestScopeContext.hasTeamScope()) {
            return requestScopeContext.getTeamId();
        }
        return currentUser.getActiveTeamId();
    }
}