package com.bemacro.organization.application.port.output;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface TeamRepository {

    Team save(Team team);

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

    Set<UUID> findDescendantTeamIds(UUID teamId);

    Set<UUID> findAncestorTeamIds(UUID teamId);

    long countByOrganizationId(UUID orgId);

    long countByParentTeamId(UUID parentTeamId);

    long countByLevelId(UUID levelId);
}
