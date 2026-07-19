package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.valueobject.CapabilityKey;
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

    private final AccessCapabilityRepository capabilityRepository;

    @GetMapping
    @RequirePermission("access.role.view")
    public ApiResponse<List<CapabilityResponse>> getAll() {
        return ApiResponse.success(capabilityRepository.findAll().stream()
                .map(this::toResponse).toList());
    }

    private CapabilityResponse toResponse(Capability capability) {
        CapabilityKey capabilityKey = CapabilityKey.fromKey(capability.getKey());
        String moduleScope = capabilityKey != null ? capabilityKey.getModuleScope().name() : null;
        return new CapabilityResponse(capability.getId(), capability.getKey(), capability.getName(),
                capability.getResourceType(), capability.getAction(), capability.getDescription(),
                capability.getStatus().name(), moduleScope);
    }
}
