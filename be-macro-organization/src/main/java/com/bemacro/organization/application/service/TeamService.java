package com.bemacro.organization.application.service;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import com.bemacro.organization.domain.exception.TeamDeletionException;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamService {

    private final TeamRepository teamRepository;

    public Team create(CreateTeamRequest request) {
        Team team = new Team();
        team.setName(request.name());
        team.setSlug(request.slug());
        team.setIsExternal(request.isExternal() != null ? request.isExternal() : false);
        team.setVendorName(request.vendorName());
        
        team.setOrganization(teamRepository.getOrganizationReference(request.organizationId()));
        team.setLevel(teamRepository.getLevelReference(request.levelId()));
        
        if (request.parentTeamId() != null) {
            Team parentTeam = teamRepository.findById(request.parentTeamId())
                .orElseThrow(() -> new TeamNotFoundException(request.parentTeamId()));
            
            team.setParentTeam(parentTeam);
            team.setDepthLevel(parentTeam.getDepthLevel() + 1);
        } else {
            team.setDepthLevel(0);
        }
        
        Team savedTeam = teamRepository.save(team);
        
        List<TeamAncestor> ancestors = buildAncestors(savedTeam);
        if (!ancestors.isEmpty()) {
            teamRepository.saveAncestors(ancestors);
        }
        
        return savedTeam;
    }

    private List<TeamAncestor> buildAncestors(Team team) {
        List<TeamAncestor> ancestors = new ArrayList<>();
        
        TeamAncestor self = new TeamAncestor();
        self.setTeam(team);
        self.setAncestor(team);
        self.setDepth(0);
        ancestors.add(self);
        
        if (team.getParentTeam() != null) {
            Set<UUID> parentAncestorIds = teamRepository.findAncestorTeamIds(team.getParentTeam().getId());
            
            List<Team> parentAncestors = parentAncestorIds.stream()
                .map(teamRepository::getTeamReference)
                .toList();
            
            for (Team ancestor : parentAncestors) {
                TeamAncestor ta = new TeamAncestor();
                ta.setTeam(team);
                ta.setAncestor(ancestor);
                ta.setDepth(1);
                ancestors.add(ta);
            }
        }
        
        return ancestors;
    }

    @Transactional(readOnly = true)
    public Team findById(UUID id) {
        return teamRepository.findById(id)
            .orElseThrow(() -> new TeamNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Team> findByOrganizationId(UUID organizationId) {
        return teamRepository.findByOrganizationId(organizationId);
    }

    @Transactional(readOnly = true)
    public List<Team> findRootTeams(UUID organizationId) {
        return teamRepository.findRootTeamsByOrganizationId(organizationId);
    }

    @Transactional(readOnly = true)
    public List<Team> findChildren(UUID parentTeamId) {
        return teamRepository.findByParentTeamId(parentTeamId);
    }

    @Transactional(readOnly = true)
    public Set<UUID> findDescendantTeamIds(UUID teamId) {
        return teamRepository.findDescendantTeamIds(teamId);
    }

    public Team update(UUID id, String name, String slug, Boolean isExternal, String vendorName) {
        Team team = findById(id);
        
        if (name != null) team.setName(name);
        if (slug != null) team.setSlug(slug);
        if (isExternal != null) team.setIsExternal(isExternal);
        if (vendorName != null) team.setVendorName(vendorName);
        
        return teamRepository.save(team);
    }

    @Transactional(readOnly = true)
    public List<Team> findTeamTree(UUID organizationId) {
        List<Team> allTeams = teamRepository.findByOrganizationIdWithLevel(organizationId);

        Map<UUID, List<Team>> childrenByParentId = allTeams.stream()
                .filter(team -> team.getParentTeam() != null)
                .collect(Collectors.groupingBy(team -> team.getParentTeam().getId()));

        for (Team team : allTeams) {
            List<Team> children = childrenByParentId.getOrDefault(team.getId(), List.of());
            team.setChildTeams(new LinkedHashSet<>(children));
        }

        return allTeams.stream()
                .filter(team -> team.getParentTeam() == null)
                .toList();
    }

    @Transactional(readOnly = true)
    public PortPage<Team> searchTeams(UUID organizationId, String search, UUID levelId, Boolean isExternal, PortPageable pageable) {
        return teamRepository.findByOrganizationIdFiltered(organizationId, search, levelId, isExternal, pageable);
    }

    public void delete(UUID id) {
        Team team = findById(id);

        long childCount = teamRepository.countByParentTeamId(id);
        if (childCount > 0) {
            throw new TeamDeletionException(id, (int) childCount);
        }

        teamRepository.deleteById(id);
    }
}
