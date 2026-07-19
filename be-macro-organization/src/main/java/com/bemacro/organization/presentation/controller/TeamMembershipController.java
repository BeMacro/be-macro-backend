package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.service.TeamMembershipService;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.TeamRole;
import com.bemacro.organization.presentation.dto.AddTeamMemberRequest;
import com.bemacro.organization.presentation.dto.TeamMembershipResponse;
import com.bemacro.organization.presentation.mapper.TeamMapper;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TeamMembershipController {

    private final TeamMembershipService membershipService;
    private final TeamMapper teamMapper;

    @PostMapping("/teams/{teamId}/members")
    @RequirePermission("team.member.manage")
    public ResponseEntity<ApiResponse<TeamMembershipResponse>> addMember(
        @PathVariable UUID teamId,
        @Valid @RequestBody AddTeamMemberRequest request
    ) {
        TeamMembership membership = membershipService.addMember(
            teamId, 
            request.userId(), 
            request.role(), 
            request.isPrimary()
        );
        return new ResponseEntity<>(ApiResponse.success(teamMapper.toMembershipResponse(membership)), HttpStatus.CREATED);
    }

    @GetMapping("/teams/{teamId}/members")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamMembershipResponse>> getTeamMembers(@PathVariable UUID teamId) {
        List<TeamMembership> memberships = membershipService.findByTeamId(teamId);
        return ApiResponse.success(teamMapper.toMembershipResponseList(memberships));
    }

    @GetMapping("/users/{userId}/teams")
    @RequirePermission("organization.view")
    public ApiResponse<List<TeamMembershipResponse>> getUserTeams(@PathVariable UUID userId) {
        List<TeamMembership> memberships = membershipService.findByUserId(userId);
        return ApiResponse.success(teamMapper.toMembershipResponseList(memberships));
    }

    @GetMapping("/teams/{teamId}/leads")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamMembershipResponse>> getTeamLeads(@PathVariable UUID teamId) {
        List<TeamMembership> memberships = membershipService.findLeads(teamId);
        return ApiResponse.success(teamMapper.toMembershipResponseList(memberships));
    }

    @PutMapping("/teams/{teamId}/members/{userId}/role")
    @RequirePermission("team.member.manage")
    public ApiResponse<TeamMembershipResponse> updateRole(
        @PathVariable UUID teamId,
        @PathVariable UUID userId,
        @RequestParam TeamRole role
    ) {
        TeamMembership membership = membershipService.updateRole(teamId, userId, role);
        return ApiResponse.success(teamMapper.toMembershipResponse(membership));
    }

    @PutMapping("/teams/{teamId}/members/{userId}/primary")
    @RequirePermission("team.member.manage")
    public ApiResponse<TeamMembershipResponse> updatePrimary(
        @PathVariable UUID teamId,
        @PathVariable UUID userId,
        @RequestParam Boolean isPrimary
    ) {
        TeamMembership membership = membershipService.updatePrimary(teamId, userId, isPrimary);
        return ApiResponse.success(teamMapper.toMembershipResponse(membership));
    }

    @DeleteMapping("/teams/{teamId}/members/{userId}")
    @RequirePermission("team.member.manage")
    public ResponseEntity<Void> removeMember(
        @PathVariable UUID teamId,
        @PathVariable UUID userId
    ) {
        membershipService.removeMember(teamId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/{userId}/accessible-teams")
    @RequirePermission("team.metric.read")
    public ApiResponse<Set<UUID>> getAccessibleTeams(@PathVariable UUID userId) {
        Set<UUID> teamIds = membershipService.getAccessibleTeamIds(userId);
        return ApiResponse.success(teamIds);
    }
}
