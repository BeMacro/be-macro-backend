package com.bemacro.access.application.port.output;

import java.util.Set;
import java.util.UUID;

public interface OrganizationQueryPort {

    Set<UUID> findDescendantTeamIds(UUID teamId);

    Set<UUID> findAncestorTeamIds(UUID teamId);

    Integer findTeamDepthLevel(UUID teamId);

    Set<UUID> findSiblingTeamIds(UUID teamId);

    boolean areTeamsInSameOrganization(UUID teamId1, UUID teamId2);

    UUID findRootTeamId(UUID teamId);

    UUID findTeamOrganizationId(UUID teamId);
}
