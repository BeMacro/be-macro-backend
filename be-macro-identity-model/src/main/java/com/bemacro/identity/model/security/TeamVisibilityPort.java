package com.bemacro.identity.model.security;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves which team ids a user is allowed to see within an organization, based on their
 * role assignments' visibility scope (OWN_TEAM_ONLY / DESCENDANTS / SAME_BRANCH / FULL_TREE).
 */
public interface TeamVisibilityPort {

    /**
     * @return Optional.empty() when the user has unrestricted (FULL_TREE) visibility —
     * callers should skip filtering in that case rather than treating it as "no teams visible".
     */
    Optional<Set<UUID>> resolveVisibleTeamIds(UUID userId, UUID organizationId);
}
