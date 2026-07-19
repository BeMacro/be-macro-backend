package com.bemacro.organization.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.dto.UserCreationResult;
import com.bemacro.organization.application.service.UserService;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import com.bemacro.organization.presentation.dto.UpdateUserRequest;
import com.bemacro.organization.presentation.dto.UserResponse;
import com.bemacro.organization.presentation.mapper.UserMapper;
import com.bemacro.organization.presentation.annotation.Audited;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @PostMapping
    @RequirePermission("organization.manage_members")
    @Audited(action = "USER_CREATE", targetType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        UserCreationResult result = userService.create(request);
        UserResponse response = userMapper.toResponse(result.user()).withTemporaryPassword(result.temporaryPassword());
        return new ResponseEntity<>(ApiResponse.success(response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("organization.view")
    public ApiResponse<UserResponse> getById(@PathVariable UUID id) {
        User user = userService.findById(id);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping("/email/{email}")
    @RequirePermission("organization.view")
    public ApiResponse<UserResponse> getByEmail(@PathVariable String email) {
        User user = userService.findByEmail(email);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping("/identity/{identity}")
    @RequirePermission("organization.view")
    public ApiResponse<UserResponse> getByIdentity(@PathVariable String identity) {
        User user = userService.findByIdentity(identity);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping
    @RequirePermission("organization.view")
    public ApiResponse<List<UserResponse>> getAll() {
        List<User> users = userService.findAll();
        return ApiResponse.success(userMapper.toResponseList(users));
    }

    @PutMapping("/{id}")
    @RequirePermission("organization.manage_members")
    @Audited(action = "USER_UPDATE", targetType = "USER")
    public ApiResponse<UserResponse> update(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateUserRequest request
    ) {
        User user = userService.update(id, request);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("organization.manage_members")
    @Audited(action = "USER_DELETE", targetType = "USER")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset-password")
    @RequirePermission("organization.manage_members")
    @Audited(action = "USER_PASSWORD_RESET", targetType = "USER")
    public ApiResponse<UserResponse> resetPassword(@PathVariable UUID id) {
        String temporaryPassword = userService.resetPassword(id);
        User user = userService.findById(id);
        UserResponse response = userMapper.toResponse(user).withTemporaryPassword(temporaryPassword);
        return ApiResponse.success(response);
    }
}
