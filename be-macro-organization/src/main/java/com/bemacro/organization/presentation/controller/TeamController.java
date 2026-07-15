package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.common.model.PortPage;
import com.bemacro.organization.application.service.TeamService;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import com.bemacro.organization.presentation.dto.TeamFilterRequest;
import com.bemacro.organization.presentation.dto.TeamResponse;
import com.bemacro.organization.presentation.dto.UpdateTeamRequest;
import com.bemacro.organization.presentation.mapper.TeamMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final TeamMapper teamMapper;

    @PostMapping
    @RequirePermission("team.create")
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
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @GetMapping("/organization/{organizationId}/roots")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getRootTeams(@PathVariable UUID organizationId) {
        List<Team> teams = teamService.findRootTeams(organizationId);
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @GetMapping("/organization/{organizationId}/tree")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamResponse>> getTeamTree(@PathVariable UUID organizationId) {
        List<Team> rootTeams = teamService.findTeamTree(organizationId);
        return ApiResponse.success(teamMapper.toTreeResponseList(rootTeams));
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
    public ApiResponse<TeamResponse> updateParent(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID parentTeamId) {
        Team team = teamService.updateParent(id, parentTeamId);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @PostMapping("/{id}/archive")
    @RequirePermission("team.archive")
    public ApiResponse<TeamResponse> archive(@PathVariable UUID id) {
        Team team = teamService.archive(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @PostMapping("/{id}/unarchive")
    @RequirePermission("team.archive")
    public ApiResponse<TeamResponse> unarchive(@PathVariable UUID id) {
        Team team = teamService.unarchive(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("team.delete")
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        teamService.delete(id);
        return ApiResponse.success(null);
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
