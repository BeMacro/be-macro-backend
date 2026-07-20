package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.service.RoleAssignmentService;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.presentation.dto.RoleAssignmentResponse;
import com.bemacro.access.presentation.request.CreateRoleAssignmentRequest;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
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
@RequestMapping("/api/v1/access/assignments")
@RequiredArgsConstructor
public class RoleAssignmentController {

    private final RoleAssignmentService assignmentService;
    private final AccessRoleRepository roleRepository;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    @RequirePermission("access.assignment.manage")
    @Audited(action = "ROLE_ASSIGNMENT_CREATE", targetType = "ROLE_ASSIGNMENT")
    public ResponseEntity<ApiResponse<RoleAssignmentResponse>> assign(@Valid @RequestBody CreateRoleAssignmentRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "error.authenticationRequired"));

        // Was previously roleRepository.findById(...).ifPresent(...): if the role didn't
        // exist, validation (including the system-role check right below) was silently
        // skipped and assign() proceeded straight to a raw FK-constraint failure instead
        // of a clean 404.
        com.bemacro.access.domain.entity.Role role = com.bemacro.exception.Assert.requirePresent(
                roleRepository.findById(request.roleId()),
                com.bemacro.access.domain.exception.AccessErrorCode.ROLE_NOT_FOUND, "access.error.roleNotFound");
        if (role.isSystemRole()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.systemRoleProtected");
        }

        RoleAssignment assignment = assignmentService.assign(
                request.roleId(), request.principalType(), request.principalId(),
                request.scopeType(), request.scopeId(), currentUser.getId());
        return new ResponseEntity<>(ApiResponse.success(toResponse(assignment)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("access.assignment.view")
    public ApiResponse<RoleAssignmentResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(toResponse(assignmentService.findById(id)));
    }

    @GetMapping
    @RequirePermission("access.assignment.view")
    public ApiResponse<List<RoleAssignmentResponse>> findByPrincipal(
            @RequestParam String principalType, @RequestParam UUID principalId) {
        return ApiResponse.success(assignmentService.findByPrincipal(principalType, principalId).stream()
                .map(this::toResponse).toList());
    }

    @GetMapping("/scope")
    @RequirePermission("access.assignment.view")
    public ApiResponse<List<RoleAssignmentResponse>> findByScope(
            @RequestParam String scopeType, @RequestParam UUID scopeId) {
        return ApiResponse.success(assignmentService.findByScope(scopeType, scopeId).stream()
                .map(this::toResponse).toList());
    }

    @DeleteMapping("/{id}")
    @RequirePermission("access.assignment.manage")
    @Audited(action = "ROLE_ASSIGNMENT_DELETE", targetType = "ROLE_ASSIGNMENT")
    public ResponseEntity<Void> unassign(@PathVariable UUID id) {
        assignmentService.unassign(id);
        return ResponseEntity.noContent().build();
    }

    private RoleAssignmentResponse toResponse(RoleAssignment a) {
        return new RoleAssignmentResponse(a.getId(), a.getRoleId(), a.getPrincipalType(),
                a.getPrincipalId(), a.getScopeType(), a.getScopeId(), a.getGrantedBy(), a.getGrantedAt());
    }
}
