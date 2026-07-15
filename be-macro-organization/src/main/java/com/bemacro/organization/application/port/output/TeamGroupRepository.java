package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.TeamGroup;
import com.bemacro.organization.domain.entity.TeamGroupMember;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamGroupRepository {

    TeamGroup save(TeamGroup group);

    Optional<TeamGroup> findById(UUID id);

    List<TeamGroup> findByOrganizationId(UUID organizationId);

    TeamGroupMember addMember(UUID groupId, UUID teamId);

    void removeMember(UUID groupId, UUID teamId);

    List<TeamGroupMember> findMembersByGroupId(UUID groupId);

    List<TeamGroup> findByTeamId(UUID teamId);

    void deleteById(UUID id);
}
