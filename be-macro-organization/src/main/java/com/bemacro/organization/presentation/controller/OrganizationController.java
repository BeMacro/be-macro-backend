package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.service.OrganizationService;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.presentation.dto.CreateOrganizationRequest;
import com.bemacro.organization.presentation.dto.OrganizationResponse;
import com.bemacro.organization.presentation.mapper.OrganizationMapper;
import com.bemacro.organization.presentation.annotation.Audited;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;
    private final OrganizationMapper organizationMapper;

    @PostMapping
    @RequirePermission("organization.manage")
    @Audited(action = "ORGANIZATION_CREATE", targetType = "ORGANIZATION")
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(@Valid @RequestBody CreateOrganizationRequest request) {
        Organization organization = organizationService.create(
                request.name(), request.slug(), request.type(), request.description(),
                request.createdBy(), request.levelNames());
        return new ResponseEntity<>(ApiResponse.success(organizationMapper.toResponse(organization)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("organization.view")
    public ApiResponse<OrganizationResponse> getById(@PathVariable java.util.UUID id) {
        Organization organization = organizationService.findById(id);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @GetMapping
    @RequirePermission("organization.view")
    public ApiResponse<List<OrganizationResponse>> getAll() {
        List<Organization> organizations = organizationService.findAll();
        return ApiResponse.success(organizationMapper.toResponseList(organizations));
    }

    @PostMapping("/{id}/levels")
    @RequirePermission("organization.manage")
    public ApiResponse<OrganizationResponse> addLevel(
        @PathVariable java.util.UUID id,
        @RequestParam String levelName
    ) {
        Organization organization = organizationService.addLevel(id, levelName);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @PutMapping("/{id}/levels/{levelIndex}")
    @RequirePermission("organization.manage")
    public ApiResponse<OrganizationResponse> updateLevel(
        @PathVariable java.util.UUID id,
        @PathVariable int levelIndex,
        @RequestParam String newName
    ) {
        Organization organization = organizationService.updateLevel(id, levelIndex, newName);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @DeleteMapping("/{id}/levels/{levelIndex}")
    @RequirePermission("organization.manage")
    public ApiResponse<OrganizationResponse> deleteLevel(
        @PathVariable java.util.UUID id,
        @PathVariable int levelIndex
    ) {
        Organization organization = organizationService.deleteLevel(id, levelIndex);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("organization.manage")
    @Audited(action = "ORGANIZATION_DELETE", targetType = "ORGANIZATION")
    public ResponseEntity<Void> delete(@PathVariable java.util.UUID id) {
        organizationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/archive")
    @RequirePermission("organization.archive")
    @Audited(action = "ORGANIZATION_ARCHIVE", targetType = "ORGANIZATION")
    public ApiResponse<OrganizationResponse> archive(@PathVariable java.util.UUID id) {
        Organization organization = organizationService.archive(id);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @PostMapping("/{id}/unarchive")
    @RequirePermission("organization.archive")
    @Audited(action = "ORGANIZATION_UNARCHIVE", targetType = "ORGANIZATION")
    public ApiResponse<OrganizationResponse> unarchive(@PathVariable java.util.UUID id) {
        Organization organization = organizationService.unarchive(id);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }
}
