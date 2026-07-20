package com.bemacro.identity.infrastructure.adapter.web;

import com.bemacro.common.context.RequestContext;
import com.bemacro.exception.ForbiddenException;
import com.bemacro.identity.application.port.output.ActiveScopeQueryPort;
import com.bemacro.identity.application.service.JitProvisioningService;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.UserSnapshot;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtClaimMappingFilter extends OncePerRequestFilter {

    private final JitProvisioningService jitProvisioningService;
    private final ActiveScopeQueryPort activeScopeQueryPort;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        RequestContext.setRequestId(RequestContext.generateRequestId());

        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            if (authentication instanceof JwtAuthenticationToken jwtAuth) {
                Jwt jwt = jwtAuth.getToken();

                String subject = jwt.getSubject();
                String email = jwt.getClaimAsString("email");
                String name = jwt.getClaimAsString("name");
                if (StringUtils.isBlank(name)) {
                    name = jwt.getClaimAsString("preferred_username");
                }
                // Absent claim treated as NOT verified (fail-closed): only an explicit
                // `true` from the IdP is trusted for account-linking decisions.
                boolean emailVerified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));

                if (StringUtils.isNotBlank(subject) && StringUtils.isNotBlank(email)) {
                    UserSnapshot userSnapshot;
                    try {
                        userSnapshot = jitProvisioningService.provision(subject, email, name, emailVerified);
                    } catch (ForbiddenException e) {
                        SecurityContextHolder.clearContext();
                        response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
                        return;
                    }

                    if ("INACTIVE".equals(userSnapshot.status())) {
                        SecurityContextHolder.clearContext();
                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "User account is deactivated");
                        return;
                    }

                    CurrentUserImpl currentUser = new CurrentUserImpl(
                            userSnapshot.id(), subject, userSnapshot.email(), userSnapshot.fullName(),
                            activeScopeQueryPort.resolveActiveOrganizationId(userSnapshot.id()).orElse(null),
                            activeScopeQueryPort.resolveActiveTeamId(userSnapshot.id()).orElse(null));

                    // Preserve original authorities from JWT
                    Collection<? extends GrantedAuthority> originalAuthorities = jwtAuth.getAuthorities();
                    List<GrantedAuthority> authorities = new ArrayList<>(originalAuthorities);
                    // Ensure ROLE_USER is present
                    if (authorities.stream().noneMatch(a -> a.getAuthority().equals("ROLE_USER"))) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
                    }

                    JwtAuthenticationToken newAuth = new JwtAuthenticationToken(
                            jwt, authorities, subject);
                    newAuth.setDetails(currentUser);
                    SecurityContextHolder.getContext().setAuthentication(newAuth);
                } else {
                    // Not rejected outright: some legitimate service-to-service tokens
                    // may not carry an email claim, and blocking them without first
                    // confirming that isn't the case would be a bigger behavior change
                    // than this fix should make. Logged so this fail-open path (no
                    // CurrentUser enrichment, no INACTIVE check performed) is at least
                    // visible instead of silent.
                    log.warn("JWT missing subject or email claim; proceeding without CurrentUser enrichment "
                            + "(INACTIVE-user check skipped for this request)");
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }

    private record CurrentUserImpl(
            java.util.UUID id, String subject, String email, String displayName,
            java.util.UUID activeOrganizationId, java.util.UUID activeTeamId
    ) implements CurrentUser {
        @Override
        public java.util.UUID getId() { return id; }
        @Override
        public String getSubject() { return subject; }
        @Override
        public String getEmail() { return email; }
        @Override
        public String getDisplayName() { return displayName; }
        @Override
        public java.util.UUID getActiveOrganizationId() { return activeOrganizationId; }
        @Override
        public java.util.UUID getActiveTeamId() { return activeTeamId; }
    }
}