package com.bemacro.identity.infrastructure.adapter.organization;

import com.bemacro.identity.application.port.output.ActiveScopeQueryPort;
import com.bemacro.organization.application.port.output.OrganizationMembershipRepository;
import com.bemacro.organization.application.port.output.TeamMembershipRepository;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.MembershipStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter that resolves a user's active organization/team scope by delegating to the
 * organization module's existing membership repositories (the identity module already
 * depends on {@code be-macro-organization}).
 *
 * <p>Resolution rule: an active scope only exists when it is unambiguous — the user has
 * exactly one active membership. Zero or more than one active memberships resolve to
 * empty so that callers keep relying on explicit URL/header scope.
 *
 * <p>All queries are wrapped so that resolution never throws; failures are logged at
 * debug level and degrade to empty. The two lookups are lightweight, indexed
 * {@code findByUserId} reads of the same order as the per-request JIT provisioning query.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActiveScopeQueryAdapter implements ActiveScopeQueryPort {

    private final OrganizationMembershipRepository organizationMembershipRepository;
    private final TeamMembershipRepository teamMembershipRepository;

    @Override
    public Optional<UUID> resolveActiveOrganizationId(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        try {
            List<OrganizationMembership> active = organizationMembershipRepository.findByUserId(userId).stream()
                    .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                    .toList();
            if (active.size() != 1) {
                return Optional.empty();
            }
            OrganizationMembership membership = active.get(0);
            return membership.getOrganization() != null
                    ? Optional.ofNullable(membership.getOrganization().getId())
                    : Optional.empty();
        } catch (DataAccessException e) {
            log.debug("Failed to resolve active organization for user {}: {}", userId, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<UUID> resolveActiveTeamId(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        try {
            List<TeamMembership> active = teamMembershipRepository.findByUserId(userId).stream()
                    .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                    .toList();
            if (active.size() != 1) {
                return Optional.empty();
            }
            TeamMembership membership = active.get(0);
            return membership.getTeam() != null
                    ? Optional.ofNullable(membership.getTeam().getId())
                    : Optional.empty();
        } catch (DataAccessException e) {
            log.debug("Failed to resolve active team for user {}: {}", userId, e.getMessage());
            return Optional.empty();
        }
    }
}
