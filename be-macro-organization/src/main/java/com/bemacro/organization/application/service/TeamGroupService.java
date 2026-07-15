package com.bemacro.organization.application.service;

import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.organization.application.port.output.TeamGroupRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.TeamGroup;
import com.bemacro.organization.domain.entity.TeamGroupMember;
import com.bemacro.organization.domain.exception.OrganizationNotFoundException;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamGroupService {

    private final TeamGroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;
    private final TeamRepository teamRepository;

public TeamGroup create(UUID organizationId, String name, String slug, String kind, String description) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new OrganizationNotFoundException(organizationId));

        TeamGroup group = new TeamGroup();
        group.setOrganization(organization);
        group.setName(name);
        group.setSlug(slug);
        group.setKind(kind != null ? kind : "CUSTOM");
        group.setDescription(description);
        return groupRepository.save(group);
    }

    @Transactional(readOnly = true)
    public TeamGroup findById(UUID id) {
        return groupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TeamGroup", id));
    }

    @Transactional(readOnly = true)
    public List<TeamGroup> findByOrganizationId(UUID organizationId) {
        return groupRepository.findByOrganizationId(organizationId);
    }

    public TeamGroupMember addTeam(UUID groupId, UUID teamId) {
        groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("TeamGroup", groupId));
        teamRepository.findById(teamId)
                .orElseThrow(() -> new TeamNotFoundException(teamId));
        return groupRepository.addMember(groupId, teamId);
    }

    public void removeTeam(UUID groupId, UUID teamId) {
        groupRepository.removeMember(groupId, teamId);
    }

    @Transactional(readOnly = true)
    public List<TeamGroupMember> findMembers(UUID groupId) {
        return groupRepository.findMembersByGroupId(groupId);
    }

    public void delete(UUID id) {
        groupRepository.deleteById(id);
    }
}
