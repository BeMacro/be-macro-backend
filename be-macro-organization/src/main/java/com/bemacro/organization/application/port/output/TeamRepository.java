package com.bemacro.organization.application.port.output;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import com.bemacro.organization.domain.enums.TeamStatus;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface TeamRepository {

    Team save(Team team);

    /**
     * Bulk status update for a set of teams (e.g. archiving a subtree) in a
     * single statement, instead of one find+save per team.
     */
    void updateStatusForTeams(Set<UUID> teamIds, TeamStatus status);

    Organization getOrganizationReference(UUID id);

    OrganizationLevel getLevelReference(UUID id);

    Team getTeamReference(UUID id);

    Optional<Team> findById(UUID id);

    List<Team> findByOrganizationId(UUID orgId);

    List<Team> findByOrganizationIdWithLevel(UUID organizationId);

    List<Team> findByParentTeamId(UUID parentTeamId);

    List<Team> findRootTeamsByOrganizationId(UUID orgId);

    PortPage<Team> findByOrganizationIdFiltered(UUID orgId, String search, UUID levelId, Boolean isExternal, PortPageable pageable);

    void deleteById(UUID id);

    void saveAncestors(List<TeamAncestor> ancestors);

    /**
     * Deletes all team_ancestors rows for the given teams (as the "team" side, i.e.
     * their own ancestor chains) — used before recomputing a subtree's ancestor
     * chain after a reparent, to avoid UNIQUE(team_id, ancestor_id) violations from
     * re-inserting rows that already exist from before the move.
     */
    void deleteAncestorsForTeams(java.util.Collection<UUID> teamIds);

    Set<UUID> findDescendantTeamIds(UUID teamId);

    Set<UUID> findAncestorTeamIds(UUID teamId);

    long countByOrganizationId(UUID orgId);

    long countByParentTeamId(UUID parentTeamId);

    long countByLevelId(UUID levelId);
}
