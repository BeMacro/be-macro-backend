package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.TeamMembershipRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.TeamRole;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.organization.domain.exception.OrganizationErrorCode;
import com.bemacro.organization.domain.exception.OrganizationException;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.domain.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamMembershipService {

    private final TeamMembershipRepository membershipRepository;
    private final TeamRepository teamRepository;
    private final UserService userService;

    public TeamMembership addMember(UUID teamId, UUID userId, TeamRole role, Boolean isPrimary) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new TeamNotFoundException(teamId));
        
        User user = userService.findById(userId);
        
        Assert.isFalse(membershipRepository.existsByTeamIdAndUserId(teamId, userId),
            OrganizationErrorCode.MEMBER_ALREADY_EXISTS,
            "organization.error.memberAlreadyExists");
        
        TeamMembership membership = new TeamMembership();
        membership.setTeam(team);
        membership.setUser(user);
        membership.setRole(role != null ? role : TeamRole.MEMBER);
        membership.setIsPrimary(isPrimary != null ? isPrimary : false);
        
        return membershipRepository.save(membership);
    }

    @Transactional(readOnly = true)
    public List<TeamMembership> findByTeamId(UUID teamId) {
        return membershipRepository.findByTeamId(teamId);
    }

    @Transactional(readOnly = true)
    public List<TeamMembership> findByUserId(UUID userId) {
        return membershipRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<TeamMembership> findLeads(UUID teamId) {
        return membershipRepository.findLeadsByTeamId(teamId);
    }

    public TeamMembership updateRole(UUID teamId, UUID userId, TeamRole role) {
        TeamMembership membership = Assert.requirePresent(
            membershipRepository.findByTeamIdAndUserId(teamId, userId),
            OrganizationErrorCode.MEMBERSHIP_NOT_FOUND,
            "organization.error.membershipNotFound");
        
        membership.setRole(role);
        return membershipRepository.save(membership);
    }

    public TeamMembership updatePrimary(UUID teamId, UUID userId, Boolean isPrimary) {
        TeamMembership membership = Assert.requirePresent(
            membershipRepository.findByTeamIdAndUserId(teamId, userId),
            OrganizationErrorCode.MEMBERSHIP_NOT_FOUND,
            "organization.error.membershipNotFound");
        
        membership.setIsPrimary(isPrimary);
        return membershipRepository.save(membership);
    }

    public void removeMember(UUID teamId, UUID userId) {
        Assert.isTrue(membershipRepository.existsByTeamIdAndUserId(teamId, userId),
            OrganizationErrorCode.MEMBERSHIP_NOT_FOUND,
            "organization.error.membershipNotFound");
        membershipRepository.deleteByTeamIdAndUserId(teamId, userId);
    }

    @Transactional(readOnly = true)
    public Set<UUID> getAccessibleTeamIds(UUID userId) {
        List<TeamMembership> memberships = membershipRepository.findByUserId(userId);
        
        Set<UUID> teamIds = memberships.stream()
            .filter(m -> m.getRole() == TeamRole.LEAD)
            .map(m -> m.getTeam().getId())
            .flatMap(teamId -> teamRepository.findDescendantTeamIds(teamId).stream())
            .collect(Collectors.toSet());
        
        memberships.stream()
            .map(m -> m.getTeam().getId())
            .forEach(teamIds::add);
        
        return teamIds;
    }
}
