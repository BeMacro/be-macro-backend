package com.bemacro.organization.application.service;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.enums.TeamStatus;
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
        if (request.parentTeamId() != null) {
            Team parentTeam = Assert.requirePresent(
                teamRepository.findById(request.parentTeamId()),
                ErrorCode.NOT_FOUND,
                "error.teamNotFound",
                request.parentTeamId()
            );
            if (parentTeam.getParentTeam() != null) {
                Set<UUID> parentAncestors = teamRepository.findAncestorTeamIds(parentTeam.getId());
                if (parentAncestors.contains(request.parentTeamId())) {
                    throw new com.bemacro.exception.BusinessException(
                        com.bemacro.exception.ErrorCode.BAD_REQUEST, "organization.error.cycleDetected");
                }
            }
        }
        Team team = new Team();
        team.setName(request.name());
        team.setSlug(request.slug());
        team.setIsExternal(request.isExternal() != null ? request.isExternal() : false);
        team.setVendorName(request.vendorName());
        
        team.setOrganization(teamRepository.getOrganizationReference(request.organizationId()));
        team.setLevel(teamRepository.getLevelReference(request.levelId()));
        
        if (request.parentTeamId() != null) {
            Team parentTeam = Assert.requirePresent(
                teamRepository.findById(request.parentTeamId()),
                ErrorCode.NOT_FOUND,
                "error.teamNotFound",
                request.parentTeamId()
            );
            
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

    /**
     * Builds the full ancestor chain for a team by walking its live parentTeam
     * pointers up to the organization root, assigning the actual distance (1, 2,
     * 3, ...) as depth. Previously every ancestor beyond the immediate parent was
     * stored with depth=1 regardless of real distance — harmless while depth>0 was
     * the only thing ever queried, but silently wrong for anything that needs the
     * real distance (e.g. a RELATION_DEPTH_LTE authorization rule).
     */
    private List<TeamAncestor> buildAncestors(Team team) {
        List<TeamAncestor> ancestors = new ArrayList<>();

        TeamAncestor self = new TeamAncestor();
        self.setTeam(team);
        self.setAncestor(team);
        self.setDepth(0);
        ancestors.add(self);

        UUID currentParentId = team.getParentTeam() != null ? team.getParentTeam().getId() : null;
        int depth = 1;
        while (currentParentId != null) {
            Team ancestorTeam = findById(currentParentId);
            TeamAncestor ta = new TeamAncestor();
            ta.setTeam(team);
            ta.setAncestor(ancestorTeam);
            ta.setDepth(depth);
            ancestors.add(ta);
            currentParentId = ancestorTeam.getParentTeam() != null ? ancestorTeam.getParentTeam().getId() : null;
            depth++;
        }

        return ancestors;
    }

@Transactional(readOnly = true)
    public Team findById(UUID id) {
        return Assert.requirePresent(teamRepository.findById(id), ErrorCode.NOT_FOUND, "error.teamNotFound", id);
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

    public Team update(UUID id, String name, String slug, Boolean isExternal, String vendorName,
                        String externalReferenceId, String source) {
        Team team = findById(id);
        
        if (name != null) team.setName(name);
        if (slug != null) team.setSlug(slug);
        if (isExternal != null) team.setIsExternal(isExternal);
        if (vendorName != null) team.setVendorName(vendorName);
        if (externalReferenceId != null) team.setExternalReferenceId(externalReferenceId);
        if (source != null) team.setSource(source);
        
        return teamRepository.save(team);
    }

    public Team updateParent(UUID id, UUID newParentTeamId) {
        Team team = findById(id);
        if (Objects.isNull(newParentTeamId)) {
            team.setParentTeam(null);
            team.setDepthLevel(0);
        } else {
            Team newParent = findById(newParentTeamId);
            Set<UUID> newParentAncestors = teamRepository.findAncestorTeamIds(newParentTeamId);
            if (newParentAncestors.contains(id) || id.equals(newParentTeamId)) {
                throw new com.bemacro.exception.BusinessException(
                    com.bemacro.exception.ErrorCode.BAD_REQUEST, "organization.error.cycleDetected");
            }
            team.setParentTeam(newParent);
            team.setDepthLevel(newParent.getDepthLevel() + 1);
        }
        Team saved = teamRepository.save(team);
        rebuildAncestorsForSubtree(saved);
        return saved;
    }

    /**
     * Recomputes team_ancestors for the given team AND every one of its descendants
     * after a reparent. Moving a team changes the ancestor chain "above" it for the
     * whole subtree, not just the team itself — the previous implementation only
     * rebuilt the moved team's own row (and did so with a UNIQUE(team_id,
     * ancestor_id) violation besides, since it never deleted the stale rows first).
     */
    private void rebuildAncestorsForSubtree(Team root) {
        Set<UUID> descendantIds = teamRepository.findDescendantTeamIds(root.getId());

        List<UUID> subtreeTeamIds = new ArrayList<>(descendantIds.size() + 1);
        subtreeTeamIds.add(root.getId());
        subtreeTeamIds.addAll(descendantIds);
        teamRepository.deleteAncestorsForTeams(subtreeTeamIds);

        List<TeamAncestor> allAncestorRows = new ArrayList<>(buildAncestors(root));
        for (UUID descendantId : descendantIds) {
            Team descendant = findById(descendantId);
            List<TeamAncestor> descendantChain = buildAncestors(descendant);
            // descendantChain.size() - 1 excludes the self(depth=0) row, giving the
            // team's actual distance from the org root — keep depthLevel consistent
            // with the rebuilt chain instead of leaving it at its pre-move value.
            descendant.setDepthLevel(descendantChain.size() - 1);
            teamRepository.save(descendant);
            allAncestorRows.addAll(descendantChain);
        }
        teamRepository.saveAncestors(allAncestorRows);
    }

    public Team archive(UUID id) {
        Team team = findById(id);
        team.setStatus(TeamStatus.ARCHIVED);
        team.setArchivedAt(java.time.Instant.now());
        saveDescendantStatus(team, TeamStatus.ARCHIVED);
        return teamRepository.save(team);
    }

    public Team unarchive(UUID id) {
        Team team = findById(id);
        team.setStatus(TeamStatus.ACTIVE);
        team.setArchivedAt(null);
        return teamRepository.save(team);
    }

    private void saveDescendantStatus(Team team, TeamStatus status) {
        Set<UUID> descendantIds = teamRepository.findDescendantTeamIds(team.getId());
        teamRepository.updateStatusForTeams(descendantIds, status);
    }

    @Transactional(readOnly = true)
    public List<Team> findTeamTree(UUID organizationId) {
        List<Team> allTeams = teamRepository.findByOrganizationIdWithLevel(organizationId);

        Map<UUID, List<Team>> childrenByParentId = allTeams.stream()
                .filter(team -> Objects.nonNull(team.getParentTeam()))
                .collect(Collectors.groupingBy(team -> team.getParentTeam().getId()));

        for (Team team : allTeams) {
            List<Team> children = childrenByParentId.getOrDefault(team.getId(), List.of());
            team.setChildTeams(new LinkedHashSet<>(children));
        }

        return allTeams.stream()
                .filter(team -> Objects.isNull(team.getParentTeam()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PortPage<Team> searchTeams(UUID organizationId, String search, UUID levelId, Boolean isExternal, PortPageable pageable) {
        return teamRepository.findByOrganizationIdFiltered(organizationId, search, levelId, isExternal, pageable);
    }

    @Transactional(readOnly = true)
    public List<Team> filterByVisibility(List<Team> teams, Optional<Set<UUID>> visibleTeamIds) {
        if (visibleTeamIds.isEmpty()) return teams;
        Set<UUID> allowed = visibleTeamIds.get();
        return teams.stream().filter(team -> allowed.contains(team.getId())).toList();
    }

    @Transactional(readOnly = true)
    public List<Team> pruneTreeByVisibility(List<Team> roots, Optional<Set<UUID>> visibleTeamIds) {
        if (visibleTeamIds.isEmpty()) return roots;
        Set<UUID> allowed = visibleTeamIds.get();
        List<Team> pruned = new ArrayList<>();
        for (Team root : roots) {
            Team prunedRoot = pruneNode(root, allowed);
            if (prunedRoot != null) pruned.add(prunedRoot);
        }
        return pruned;
    }

    private Team pruneNode(Team team, Set<UUID> allowed) {
        Set<Team> prunedChildren = new HashSet<>();
        for (Team child : team.getChildTeams()) {
            Team prunedChild = pruneNode(child, allowed);
            if (prunedChild != null) prunedChildren.add(prunedChild);
        }
        team.setChildTeams(prunedChildren);
        if (allowed.contains(team.getId()) || !prunedChildren.isEmpty()) {
            return team;
        }
        return null;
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
