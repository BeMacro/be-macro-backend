package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.OrganizationService;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.presentation.dto.CreateOrganizationRequest;
import com.bemacro.organization.presentation.dto.OrganizationResponse;
import com.bemacro.organization.presentation.mapper.OrganizationMapper;
import com.bemacro.common.model.ApiResponse;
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
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(@RequestBody CreateOrganizationRequest request) {
        Organization organization = organizationService.create(request.name(), request.levelNames());
        return new ResponseEntity<>(ApiResponse.success(organizationMapper.toResponse(organization)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ApiResponse<OrganizationResponse> getById(@PathVariable java.util.UUID id) {
        Organization organization = organizationService.findById(id);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @GetMapping
    public ApiResponse<List<OrganizationResponse>> getAll() {
        List<Organization> organizations = organizationService.findAll();
        return ApiResponse.success(organizationMapper.toResponseList(organizations));
    }

    @PostMapping("/{id}/levels")
    public ApiResponse<OrganizationResponse> addLevel(
        @PathVariable java.util.UUID id,
        @RequestParam String levelName
    ) {
        Organization organization = organizationService.addLevel(id, levelName);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @PutMapping("/{id}/levels/{levelIndex}")
    public ApiResponse<OrganizationResponse> updateLevel(
        @PathVariable java.util.UUID id,
        @PathVariable int levelIndex,
        @RequestParam String newName
    ) {
        Organization organization = organizationService.updateLevel(id, levelIndex, newName);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @DeleteMapping("/{id}/levels/{levelIndex}")
    public ApiResponse<OrganizationResponse> deleteLevel(
        @PathVariable java.util.UUID id,
        @PathVariable int levelIndex
    ) {
        Organization organization = organizationService.deleteLevel(id, levelIndex);
        return ApiResponse.success(organizationMapper.toResponse(organization));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable java.util.UUID id) {
        organizationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
