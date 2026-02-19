package com.bemacro.organization.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.organization.application.service.TeamService;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import com.bemacro.organization.presentation.dto.TeamResponse;
import com.bemacro.organization.presentation.dto.UpdateTeamRequest;
import com.bemacro.organization.presentation.mapper.TeamMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final TeamMapper teamMapper;

    @PostMapping
    public ApiResponse<TeamResponse> create(@Valid @RequestBody CreateTeamRequest request) {
        Team team = teamService.create(request);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @GetMapping("/{id}")
    public ApiResponse<TeamResponse> getById(@PathVariable java.util.UUID id) {
        Team team = teamService.findById(id);
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @GetMapping("/organization/{organizationId}")
    public ApiResponse<List<TeamResponse>> getByOrganization(@PathVariable java.util.UUID organizationId) {
        List<Team> teams = teamService.findByOrganizationId(organizationId);
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @GetMapping("/organization/{organizationId}/roots")
    public ApiResponse<List<TeamResponse>> getRootTeams(@PathVariable java.util.UUID organizationId) {
        List<Team> teams = teamService.findRootTeams(organizationId);
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @GetMapping("/{parentId}/children")
    public ApiResponse<List<TeamResponse>> getChildren(@PathVariable java.util.UUID parentId) {
        List<Team> teams = teamService.findChildren(parentId);
        return ApiResponse.success(teamMapper.toResponseList(teams));
    }

    @PutMapping("/{id}")
    public ApiResponse<TeamResponse> update(
        @PathVariable java.util.UUID id,
        @Valid @RequestBody UpdateTeamRequest request
    ) {
        Team team = teamService.update(id, request.getName(), request.getSlug(), 
            request.getIsExternal(), request.getVendorName());
        return ApiResponse.success(teamMapper.toResponse(team));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable java.util.UUID id) {
        teamService.delete(id);
        return ApiResponse.success(null);
    }
}
