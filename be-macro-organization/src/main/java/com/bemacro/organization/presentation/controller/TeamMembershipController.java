package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.TeamMembershipService;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.TeamRole;
import com.bemacro.organization.presentation.dto.AddMemberRequest;
import com.bemacro.organization.presentation.dto.TeamMembershipResponse;
import com.bemacro.organization.presentation.mapper.TeamMapper;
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
    public ResponseEntity<TeamMembershipResponse> addMember(
        @PathVariable UUID teamId,
        @RequestBody AddMemberRequest request
    ) {
        TeamMembership membership = membershipService.addMember(
            teamId, 
            request.userId(), 
            request.role(), 
            request.isPrimary()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(teamMapper.toMembershipResponse(membership));
    }

    @GetMapping("/teams/{teamId}/members")
    public ResponseEntity<List<TeamMembershipResponse>> getTeamMembers(@PathVariable UUID teamId) {
        List<TeamMembership> memberships = membershipService.findByTeamId(teamId);
        return ResponseEntity.ok(teamMapper.toMembershipResponseList(memberships));
    }

    @GetMapping("/users/{userId}/teams")
    public ResponseEntity<List<TeamMembershipResponse>> getUserTeams(@PathVariable UUID userId) {
        List<TeamMembership> memberships = membershipService.findByUserId(userId);
        return ResponseEntity.ok(teamMapper.toMembershipResponseList(memberships));
    }

    @GetMapping("/teams/{teamId}/leads")
    public ResponseEntity<List<TeamMembershipResponse>> getTeamLeads(@PathVariable UUID teamId) {
        List<TeamMembership> memberships = membershipService.findLeads(teamId);
        return ResponseEntity.ok(teamMapper.toMembershipResponseList(memberships));
    }

    @PutMapping("/teams/{teamId}/members/{userId}/role")
    public ResponseEntity<TeamMembershipResponse> updateRole(
        @PathVariable UUID teamId,
        @PathVariable UUID userId,
        @RequestParam TeamRole role
    ) {
        TeamMembership membership = membershipService.updateRole(teamId, userId, role);
        return ResponseEntity.ok(teamMapper.toMembershipResponse(membership));
    }

    @PutMapping("/teams/{teamId}/members/{userId}/primary")
    public ResponseEntity<TeamMembershipResponse> updatePrimary(
        @PathVariable UUID teamId,
        @PathVariable UUID userId,
        @RequestParam Boolean isPrimary
    ) {
        TeamMembership membership = membershipService.updatePrimary(teamId, userId, isPrimary);
        return ResponseEntity.ok(teamMapper.toMembershipResponse(membership));
    }

    @DeleteMapping("/teams/{teamId}/members/{userId}")
    public ResponseEntity<Void> removeMember(
        @PathVariable UUID teamId,
        @PathVariable UUID userId
    ) {
        membershipService.removeMember(teamId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/{userId}/accessible-teams")
    public ResponseEntity<Set<UUID>> getAccessibleTeams(@PathVariable UUID userId) {
        Set<UUID> teamIds = membershipService.getAccessibleTeamIds(userId);
        return ResponseEntity.ok(teamIds);
    }
}
