package com.bemacro.identity.infrastructure.adapter.web;

import com.bemacro.exception.ForbiddenException;
import com.bemacro.identity.application.port.output.ActiveScopeQueryPort;
import com.bemacro.identity.application.service.JitProvisioningService;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.UserSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Resolves the current user directly from the JWT already present in the SecurityContext,
 * independent of filter registration order — avoids relying on a filter having pre-enriched
 * the Authentication's details before this provider runs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    private final JitProvisioningService jitProvisioningService;
    private final ActiveScopeQueryPort activeScopeQueryPort;

    @Override
    public Optional<CurrentUser> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }

        Object details = auth.getDetails();
        if (details instanceof CurrentUser currentUser) {
            return Optional.of(currentUser);
        }

        Object principal = auth.getPrincipal();
        if (principal instanceof CurrentUser currentUser) {
            return Optional.of(currentUser);
        }

        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            return resolveFromJwt(jwtAuth.getToken());
        }

        return Optional.empty();
    }

    private Optional<CurrentUser> resolveFromJwt(Jwt jwt) {
        String subject = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String name = jwt.getClaimAsString("name");
        if (StringUtils.isBlank(name)) {
            name = jwt.getClaimAsString("preferred_username");
        }

        if (StringUtils.isBlank(subject) || StringUtils.isBlank(email)) {
            log.warn("JWT missing subject or email claim; cannot resolve CurrentUser for this request");
            return Optional.empty();
        }

        boolean emailVerified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
        UserSnapshot userSnapshot;
        try {
            userSnapshot = jitProvisioningService.provision(subject, email, name, emailVerified);
        } catch (ForbiddenException e) {
            log.warn("JIT provisioning refused for subject={}: {}", subject, e.getMessage());
            return Optional.empty();
        }
        if ("INACTIVE".equals(userSnapshot.status())) {
            return Optional.empty();
        }
        return Optional.of(new ResolvedCurrentUser(
                userSnapshot.id(), subject, userSnapshot.email(), userSnapshot.fullName(),
                activeScopeQueryPort.resolveActiveOrganizationId(userSnapshot.id()).orElse(null),
                activeScopeQueryPort.resolveActiveTeamId(userSnapshot.id()).orElse(null)));
    }

    private record ResolvedCurrentUser(UUID id, String subject, String email, String displayName,
                                       UUID activeOrganizationId, UUID activeTeamId) implements CurrentUser {
        @Override
        public UUID getId() { return id; }
        @Override
        public String getSubject() { return subject; }
        @Override
        public String getEmail() { return email; }
        @Override
        public String getDisplayName() { return displayName; }
        @Override
        public UUID getActiveOrganizationId() { return activeOrganizationId; }
        @Override
        public UUID getActiveTeamId() { return activeTeamId; }
    }
}
