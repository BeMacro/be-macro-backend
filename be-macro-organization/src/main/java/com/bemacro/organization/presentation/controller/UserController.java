package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.UserService;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import com.bemacro.organization.presentation.dto.UpdateUserRequest;
import com.bemacro.organization.presentation.dto.UserResponse;
import com.bemacro.organization.presentation.mapper.UserMapper;
import com.bemacro.common.model.ApiResponse;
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
    public ResponseEntity<ApiResponse<UserResponse>> create(@RequestBody CreateUserRequest request) {
        User user = userService.create(request);
        return new ResponseEntity<>(ApiResponse.success(userMapper.toResponse(user)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getById(@PathVariable UUID id) {
        User user = userService.findById(id);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping("/email/{email}")
    public ApiResponse<UserResponse> getByEmail(@PathVariable String email) {
        User user = userService.findByEmail(email);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping("/identity/{identity}")
    public ApiResponse<UserResponse> getByIdentity(@PathVariable String identity) {
        User user = userService.findByIdentity(identity);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @GetMapping
    public ApiResponse<List<UserResponse>> getAll() {
        List<User> users = userService.findAll();
        return ApiResponse.success(userMapper.toResponseList(users));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserResponse> update(
        @PathVariable UUID id,
        @RequestBody UpdateUserRequest request
    ) {
        User user = userService.update(id, request);
        return ApiResponse.success(userMapper.toResponse(user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
