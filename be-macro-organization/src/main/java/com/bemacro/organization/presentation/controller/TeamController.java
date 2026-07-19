package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.identity.model.security.TeamVisibilityPort;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.common.model.PortPage;
import com.bemacro.organization.application.service.TeamService;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.presentation.annotation.Audited;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import com.bemacro.organization.presentation.dto.TeamFilterRequest;
import com.bemacro.organization.presentation.dto.TeamResponse;
import com.bemacro.organization.presentation.dto.UpdateTeamRequest;
import com.bemacro.organization.presentation.mapper.TeamMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final TeamMapper teamMapper;
    private final TeamVisibilityPort teamVisibilityPort;
    private final CurrentUserProvider currentUserProvider;

    /** Optional.empty() means unrestricted — the caller has FULL_TREE visibility (or the request is unauthenticated, e.g. permit-all dev mode). */
    private Optional<Set<UUID>> resolveVisibleTeamIds(UUID organizationId) {
        return currentUserProvider.getCurrentUser()
                .map(CurrentUser::getId)
                .flatMap(userId -> teamVisibilityPort.resolveVisibleTeamIds(userId, organizationId));
    }

    @PostMapping
    @RequirePermission("team.create")
    @Audited(action = "TEAM_CREATE", targetType = "TEAM")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TeamResponse> create(@Valid @RequestBody CreateTeamRequest request) {
        Team team = teamService.create(request);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @GetMapping("/{id}")
    @RequirePermission("team.metric.read")
    public ApiResponse<TeamResponse> getById(@PathVariable UUID id) {
        Team team = teamService.findById(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @GetMapping("/organization/{organizationId}")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getByOrganization(@PathVariable UUID organizationId) {
        List<Team> teams = teamService.findByOrganizationId(organizationId);
        List<Team> visible = filterByVisibility(teams, resolveVisibleTeamIds(organizationId));
        return ApiResponse.success(teamMapper.toResponseList(visible));
    }

    @GetMapping("/organization/{organizationId}/roots")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getRootTeams(@PathVariable UUID organizationId) {
        List<Team> teams = teamService.findRootTeams(organizationId);
        List<Team> visible = filterByVisibility(teams, resolveVisibleTeamIds(organizationId));
        return ApiResponse.success(teamMapper.toResponseList(visible));
    }

    @GetMapping("/organization/{organizationId}/tree")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getTeamTree(@PathVariable UUID organizationId) {
        List<Team> rootTeams = teamService.findTeamTree(organizationId);
        List<Team> visible = pruneTreeByVisibility(rootTeams, resolveVisibleTeamIds(organizationId));
        return ApiResponse.success(teamMapper.toTreeResponseList(visible));
    }

    private List<Team> filterByVisibility(List<Team> teams, Optional<Set<UUID>> visibleTeamIds) {
        if (visibleTeamIds.isEmpty()) return teams;
        Set<UUID> allowed = visibleTeamIds.get();
        return teams.stream().filter(team -> allowed.contains(team.getId())).toList();
    }

    /** Keeps a tree node if it's visible or has at least one visible descendant, pruning its children to only visible branches. */
    private List<Team> pruneTreeByVisibility(List<Team> roots, Optional<Set<UUID>> visibleTeamIds) {
        if (visibleTeamIds.isEmpty()) return roots;
        Set<UUID> allowed = visibleTeamIds.get();
        List<Team> pruned = new java.util.ArrayList<>();
        for (Team root : roots) {
            Team prunedRoot = pruneNode(root, allowed);
            if (prunedRoot != null) pruned.add(prunedRoot);
        }
        return pruned;
    }

    private Team pruneNode(Team team, Set<UUID> allowed) {
        Set<Team> prunedChildren = new java.util.HashSet<>();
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

    @GetMapping("/organization/{organizationId}/search")
    @RequirePermission("team.metric.read")
    public ApiResponse<PageResponse<TeamResponse>> searchTeams(
            @PathVariable UUID organizationId,
            @Valid @ModelAttribute TeamFilterRequest filter) {
        PortPage<Team> page = teamService.searchTeams(organizationId, filter.getSearch(),
                filter.getLevelId(), filter.getIsExternal(), filter.toPortPageable("name"));
        return ApiResponse.success(PageResponse.from(page, teamMapper::toResponse));
    }

    @GetMapping("/{parentId}/children")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getChildren(@PathVariable UUID parentId) {
        List<Team> teams = teamService.findChildren(parentId);
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @PutMapping("/{id}")
    @RequirePermission("team.update")
    @Audited(action = "TEAM_UPDATE", targetType = "TEAM")
    public ApiResponse<TeamResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTeamRequest request) {
        Team team = teamService.update(id, request.getName(), request.getSlug(),
                request.getIsExternal(), request.getVendorName(),
                request.getExternalReferenceId(), request.getSource());
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @PutMapping("/{id}/parent")
    @RequirePermission("team.update")
    @Audited(action = "TEAM_UPDATE_PARENT", targetType = "TEAM")
    public ApiResponse<TeamResponse> updateParent(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID parentTeamId) {
        Team team = teamService.updateParent(id, parentTeamId);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @PostMapping("/{id}/archive")
    @RequirePermission("team.archive")
    @Audited(action = "TEAM_ARCHIVE", targetType = "TEAM")
    public ApiResponse<TeamResponse> archive(@PathVariable UUID id) {
        Team team = teamService.archive(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @PostMapping("/{id}/unarchive")
    @RequirePermission("team.archive")
    @Audited(action = "TEAM_UNARCHIVE", targetType = "TEAM")
    public ApiResponse<TeamResponse> unarchive(@PathVariable UUID id) {
        Team team = teamService.unarchive(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("team.delete")
    @Audited(action = "TEAM_DELETE", targetType = "TEAM")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        teamService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/descendants")
    @RequirePermission("team.metric.read")
    public ApiResponse<Set<UUID>> getDescendants(@PathVariable UUID id) {
        return ApiResponse.success(teamService.findDescendantTeamIds(id));
    }

    @GetMapping("/organization/{organizationId}/descendants")
    @RequirePermission("team.metric.read")
    public ApiResponse<java.util.Map<UUID, Set<UUID>>> getSubtreeMap(
            @PathVariable UUID organizationId) {
        List<Team> roots = teamService.findRootTeams(organizationId);
        java.util.Map<UUID, Set<UUID>> map = new java.util.HashMap<>();
        for (Team root : roots) {
            map.put(root.getId(), teamService.findDescendantTeamIds(root.getId()));
        }
        return ApiResponse.success(map);
    }
}
