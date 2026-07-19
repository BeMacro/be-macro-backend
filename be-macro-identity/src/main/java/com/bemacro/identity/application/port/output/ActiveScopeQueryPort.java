package com.bemacro.identity.application.port.output;

import java.util.Optional;
import java.util.UUID;

/**
 * Read-only outbound port for deterministically resolving a user's active
 * organization/team scope from their existing memberships.
 *
 * <p>There is no stored "active selection" for a user; the active scope is derived
 * from membership data owned by the organization module. Implementations must be
 * null-safe and must never propagate exceptions to callers (resolution failures
 * degrade to {@link Optional#empty()}), so that {@code CurrentUser} accessors that
 * rely on this port never throw on a request hot path.
 */
public interface ActiveScopeQueryPort {

    /**
     * Resolves the active organization for the given user.
     *
     * @return the organization id when the user has exactly one active organization
     * membership; {@link Optional#empty()} when there are zero or more than one
     * (ambiguous — callers keep relying on URL/header scope).
     */
    Optional<UUID> resolveActiveOrganizationId(UUID userId);

    /**
     * Resolves the active team for the given user.
     *
     * @return the team id when the user has exactly one active team membership;
     * {@link Optional#empty()} when there are zero or more than one.
     */
    Optional<UUID> resolveActiveTeamId(UUID userId);
}
