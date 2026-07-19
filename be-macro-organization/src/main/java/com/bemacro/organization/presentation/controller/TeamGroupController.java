package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.organization.application.service.TeamGroupService;
import com.bemacro.organization.domain.entity.TeamGroup;
import com.bemacro.organization.domain.entity.TeamGroupMember;
import com.bemacro.organization.presentation.dto.CreateTeamGroupRequest;
import com.bemacro.organization.presentation.dto.TeamGroupMemberResponse;
import com.bemacro.organization.presentation.dto.TeamGroupResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/groups")
@RequiredArgsConstructor
public class TeamGroupController {

    private final TeamGroupService teamGroupService;

    @PostMapping
    @RequirePermission("team_group.manage")
    public ResponseEntity<ApiResponse<TeamGroupResponse>> create(
            @PathVariable UUID orgId,
            @Valid @RequestBody CreateTeamGroupRequest request) {
        TeamGroup group = teamGroupService.create(orgId, request.name(), request.slug(), request.kind(), request.description());
        return new ResponseEntity<>(ApiResponse.success(toResponse(group)), HttpStatus.CREATED);
    }

    @GetMapping
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamGroupResponse>> getByOrganization(@PathVariable UUID orgId) {
        return ApiResponse.success(teamGroupService.findByOrganizationId(orgId).stream()
                .map(this::toResponse).toList());
    }

    @GetMapping("/{id}")
    @RequirePermission("team.metric.read")
    public ApiResponse<TeamGroupResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(toResponse(teamGroupService.findById(id)));
    }

    @PostMapping("/{groupId}/teams/{teamId}")
    @RequirePermission("team_group.manage")
    public ResponseEntity<Void> addTeam(@PathVariable UUID groupId, @PathVariable UUID teamId) {
        teamGroupService.addTeam(groupId, teamId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{groupId}/teams/{teamId}")
    @RequirePermission("team_group.manage")
    public ResponseEntity<Void> removeTeam(@PathVariable UUID groupId, @PathVariable UUID teamId) {
        teamGroupService.removeTeam(groupId, teamId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{groupId}/teams")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamGroupMemberResponse>> getMembers(@PathVariable UUID groupId) {
        return ApiResponse.success(teamGroupService.findMembers(groupId).stream()
                .map(this::toMemberResponse).toList());
    }

    @DeleteMapping("/{id}")
    @RequirePermission("team_group.manage")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        teamGroupService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private TeamGroupMemberResponse toMemberResponse(TeamGroupMember member) {
        return new TeamGroupMemberResponse(
                member.getId(),
                member.getGroup() != null ? member.getGroup().getId() : null,
                member.getTeam() != null ? member.getTeam().getId() : null,
                member.getGroup() != null ? member.getGroup().getName() : null,
                member.getTeam() != null ? member.getTeam().getName() : null
        );
    }

    private TeamGroupResponse toResponse(TeamGroup group) {
        return new TeamGroupResponse(group.getId(), group.getName(), group.getSlug(),
                group.getKind(), group.getDescription());
    }
}
