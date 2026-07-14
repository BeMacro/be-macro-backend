package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.organization.domain.exception.OrganizationDeletionException;
import com.bemacro.organization.domain.exception.OrganizationLevelDeletionException;
import com.bemacro.organization.domain.exception.OrganizationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final TeamRepository teamRepository;

    public Organization create(String name, List<String> levelNames) {
        Organization organization = new Organization();
        organization.setName(name);
        
        for (int i = 0; i < levelNames.size(); i++) {
            OrganizationLevel level = new OrganizationLevel();
            level.setOrganization(organization);
            level.setName(levelNames.get(i));
            level.setLevelIndex(i);
            organization.getLevels().add(level);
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
}
