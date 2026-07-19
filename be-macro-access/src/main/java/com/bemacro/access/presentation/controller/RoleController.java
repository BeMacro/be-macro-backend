package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.service.RoleService;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.presentation.dto.RoleResponse;
import com.bemacro.access.presentation.request.CreateRoleRequest;
import com.bemacro.access.presentation.request.UpdateRoleRequest;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.presentation.annotation.Audited;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/access/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;
    private final AccessRoleRepository roleRepository;

    @PostMapping
    @RequirePermission("access.role.manage")
    @Audited(action = "ROLE_CREATE", targetType = "ROLE")
    public ResponseEntity<ApiResponse<RoleResponse>> create(@Valid @RequestBody CreateRoleRequest request) {
        Role role = roleService.create(request.name(), request.description(), request.organizationId(),
            request.capabilityIds(), request.hierarchyScopeMin(), request.hierarchyScopeMax(),
            request.visibilityScope(), request.moduleScopes(), request.conditionTree());
        return new ResponseEntity<>(ApiResponse.success(toResponse(role)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("access.role.view")
    public ApiResponse<RoleResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(toResponse(roleService.findById(id)));
    }

    @GetMapping
    @RequirePermission("access.role.view")
    public ApiResponse<List<RoleResponse>> getByOrganization(@RequestParam UUID organizationId) {
        return ApiResponse.success(roleService.findByOrganizationId(organizationId).stream()
                .map(this::toResponse).toList());
    }

    @GetMapping("/available")
    @RequirePermission("access.role.view")
    public ApiResponse<List<RoleResponse>> getAvailable(@RequestParam UUID organizationId) {
        return ApiResponse.success(roleService.findAvailableForOrg(organizationId).stream()
                .map(this::toResponse).toList());
    }

    @GetMapping("/{id}/capabilities")
    @RequirePermission("access.role.view")
    public ApiResponse<List<UUID>> getCapabilities(@PathVariable UUID id) {
        return ApiResponse.success(roleService.getCapabilityIds(id));
    }

    @PutMapping("/{id}")
    @RequirePermission("access.role.manage")
    @Audited(action = "ROLE_UPDATE", targetType = "ROLE")
    public ApiResponse<RoleResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.success(toResponse(roleService.update(id, request.name(), request.description(),
            request.capabilityIds(), request.hierarchyScopeMin(), request.hierarchyScopeMax(),
            request.visibilityScope(), request.moduleScopes(), request.conditionTree())));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("access.role.manage")
    @Audited(action = "ROLE_DELETE", targetType = "ROLE")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        roleService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getOrganizationId(), role.getName(),
                role.getDescription(), role.isSystemRole(), role.getStatus().name(),
                role.getHierarchyScopeMin(), role.getHierarchyScopeMax(),
                role.getVisibilityScope(), role.getModuleScopes(), role.getConditionTree(),
                roleService.getCapabilityIds(role.getId()));
    }
}
