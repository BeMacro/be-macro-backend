package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.service.CapabilityService;
import com.bemacro.access.presentation.dto.CapabilityResponse;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/access/capabilities")
@RequiredArgsConstructor
public class CapabilityController {

    private final CapabilityService capabilityService;

    @GetMapping
    @RequirePermission("access.role.view")
    public ApiResponse<List<CapabilityResponse>> getAll() {
        return ApiResponse.success(capabilityService.getAllCapabilities());
    }
}
