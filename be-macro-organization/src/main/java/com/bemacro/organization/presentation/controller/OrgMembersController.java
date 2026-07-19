package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.organization.application.service.OrganizationService;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.presentation.dto.AddMemberRequest;
import com.bemacro.organization.presentation.dto.MembershipResponse;
import com.bemacro.organization.presentation.mapper.OrganizationMapper;
import com.bemacro.organization.presentation.annotation.Audited;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/members")
@RequiredArgsConstructor
public class OrgMembersController {

    private final OrganizationService organizationService;
    private final OrganizationMapper mapper;

    @GetMapping
    @RequirePermission("organization.view")
    public ApiResponse<List<MembershipResponse>> getMembers(@PathVariable UUID orgId) {
        return ApiResponse.success(organizationService.findMembers(orgId).stream()
                .map(mapper::toMembershipResponse)
                .toList());
    }

    @PostMapping
    @RequirePermission("organization.manage_members")
    @Audited(action = "MEMBER_ADD", targetType = "ORGANIZATION_MEMBER")
    public ResponseEntity<ApiResponse<MembershipResponse>> addMember(
            @PathVariable UUID orgId,
            @Valid @RequestBody AddMemberRequest request) {
        OrganizationMembership membership = organizationService.addMember(
                orgId, request.userId(), request.roleCode(), request.workforceType());
        return new ResponseEntity<>(ApiResponse.success(mapper.toMembershipResponse(membership)), HttpStatus.CREATED);
    }

    @PutMapping("/{userId}")
    @RequirePermission("organization.manage_members")
    @Audited(action = "MEMBER_UPDATE", targetType = "ORGANIZATION_MEMBER")
    public ApiResponse<MembershipResponse> updateMember(
            @PathVariable UUID orgId,
            @PathVariable UUID userId,
            @Valid @RequestBody AddMemberRequest request) {
        OrganizationMembership membership = organizationService.updateMember(
                orgId, userId, request.roleCode(), request.workforceType());
        return ApiResponse.success(mapper.toMembershipResponse(membership));
    }

    @DeleteMapping("/{userId}")
    @RequirePermission("organization.manage_members")
    @Audited(action = "MEMBER_REMOVE", targetType = "ORGANIZATION_MEMBER")
    public ResponseEntity<Void> removeMember(@PathVariable UUID orgId, @PathVariable UUID userId) {
        organizationService.removeMember(orgId, userId);
        return ResponseEntity.noContent().build();
    }
}
