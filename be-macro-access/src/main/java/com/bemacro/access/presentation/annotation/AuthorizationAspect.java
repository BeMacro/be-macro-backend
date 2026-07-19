package com.bemacro.access.presentation.annotation;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.presentation.context.RequestScopeContext;
import com.bemacro.exception.UnauthorizedException;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Aspect
@Component
@Order(0)
@RequiredArgsConstructor
public class AuthorizationAspect {

    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;
    private final RequestScopeContext requestScopeContext;
    private final HttpServletRequest httpServletRequest;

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
        String headerOrgId = httpServletRequest.getHeader("X-Organization-Id");
        if (StringUtils.isNotBlank(headerOrgId)) {
            try { return UUID.fromString(headerOrgId); } catch (IllegalArgumentException ignored) {}
        }
        return currentUser.getActiveOrganizationId();
    }

    private UUID resolveTeamId(CurrentUser currentUser) {
        if (requestScopeContext.hasTeamScope()) {
            return requestScopeContext.getTeamId();
        }
        String headerTeamId = httpServletRequest.getHeader("X-Team-Id");
        if (StringUtils.isNotBlank(headerTeamId)) {
            try { return UUID.fromString(headerTeamId); } catch (IllegalArgumentException ignored) {}
        }
        return currentUser.getActiveTeamId();
    }
}