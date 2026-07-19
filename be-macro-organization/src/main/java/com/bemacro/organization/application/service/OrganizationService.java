package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.OrganizationMembershipRepository;
import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.MembershipStatus;
import com.bemacro.organization.domain.enums.OrganizationStatus;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.organization.domain.exception.OrganizationDeletionException;
import com.bemacro.organization.domain.exception.OrganizationLevelDeletionException;
import com.bemacro.organization.domain.exception.OrganizationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final TeamRepository teamRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final UserService userService;

    public Organization create(String name, String slug, String type, String description, UUID createdBy, List<String> levelNames) {
        Organization organization = new Organization();
        organization.setName(name);
        organization.setSlug(slug);
        organization.setType(type);
        organization.setDescription(description);
        organization.setCreatedBy(createdBy);
        
        if (levelNames != null) {
            for (int i = 0; i < levelNames.size(); i++) {
                OrganizationLevel level = new OrganizationLevel();
                level.setOrganization(organization);
                level.setName(levelNames.get(i));
                level.setLevelIndex(i);
                organization.getLevels().add(level);
            }
        }
        
        return organizationRepository.save(organization);
    }

    @Transactional(readOnly = true)
    public Organization findById(UUID id) {
        return organizationRepository.findById(id)
            .orElseThrow(() -> new OrganizationNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Organization> findAll() {
        return organizationRepository.findAll();
    }

    public Organization addLevel(UUID organizationId, String levelName) {
        Organization organization = findById(organizationId);
        
        int nextIndex = organization.getLevels().size();
        
        OrganizationLevel level = new OrganizationLevel();
        level.setOrganization(organization);
        level.setName(levelName);
        level.setLevelIndex(nextIndex);
        organization.getLevels().add(level);
        
        return organizationRepository.save(organization);
    }

    public Organization updateLevel(UUID organizationId, int levelIndex, String newName) {
        Organization organization = findById(organizationId);
        
        organization.getLevels().stream()
            .filter(l -> l.getLevelIndex() == levelIndex)
            .findFirst()
            .ifPresent(level -> level.setName(newName));
        
        return organizationRepository.save(organization);
    }

    public Organization deleteLevel(UUID organizationId, int levelIndex) {
        Organization organization = findById(organizationId);
        
        OrganizationLevel levelToDelete = organization.getLevels().stream()
            .filter(l -> l.getLevelIndex() == levelIndex)
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("OrganizationLevel", levelIndex));
        
        long teamCount = teamRepository.countByLevelId(levelToDelete.getId());
        if (teamCount > 0) {
            throw new OrganizationLevelDeletionException(levelToDelete.getId(), (int) teamCount);
        }
        
        organization.getLevels().remove(levelToDelete);
        
        for (int i = 0; i < organization.getLevels().size(); i++) {
            organization.getLevels().get(i).setLevelIndex(i);
        }
        
        return organizationRepository.save(organization);
    }

    public void delete(UUID id) {
        Organization organization = findById(id);
        
        long teamCount = teamRepository.countByOrganizationId(id);
        if (teamCount > 0) {
            throw new OrganizationDeletionException(id, (int) teamCount);
        }
        
        organizationRepository.deleteById(organization.getId());
    }

    // ==================== Archive ====================

    public Organization archive(UUID id) {
        Organization organization = findById(id);
        organization.setStatus(OrganizationStatus.ARCHIVED);
        organization.setArchivedAt(Instant.now());
        return organizationRepository.save(organization);
    }

    public Organization unarchive(UUID id) {
        Organization organization = findById(id);
        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setArchivedAt(null);
        return organizationRepository.save(organization);
    }

    // ==================== Membership ====================

    @Transactional(readOnly = true)
    public List<OrganizationMembership> findMembers(UUID organizationId) {
        findById(organizationId);
        return membershipRepository.findByOrganizationId(organizationId);
    }

    public OrganizationMembership addMember(UUID organizationId, UUID userId, String roleCode, String workforceType) {
        Organization organization = findById(organizationId);
        User user = userService.findById(userId);

        OrganizationMembership membership = new OrganizationMembership();
        membership.setOrganization(organization);
        membership.setUser(user);
        membership.setRoleCode(roleCode);
        membership.setWorkforceType(workforceType != null ? 
                com.bemacro.organization.domain.enums.WorkforceType.valueOf(workforceType) : null);
        membership.setJoinedAt(Instant.now());
        membership.setStatus(MembershipStatus.ACTIVE);
        return membershipRepository.save(membership);
    }

    public OrganizationMembership updateMember(UUID organizationId, UUID userId, String roleCode, String workforceType) {
        OrganizationMembership membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new com.bemacro.exception.ResourceNotFoundException("OrganizationMembership", userId));
        if (roleCode != null) membership.setRoleCode(roleCode);
        if (workforceType != null) {
            membership.setWorkforceType(com.bemacro.organization.domain.enums.WorkforceType.valueOf(workforceType));
        }
        return membershipRepository.save(membership);
    }

    public void removeMember(UUID organizationId, UUID userId) {
        OrganizationMembership membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new com.bemacro.exception.ResourceNotFoundException("OrganizationMembership", userId));
        membership.setStatus(MembershipStatus.ARCHIVED);
        membershipRepository.save(membership);
    }
}
