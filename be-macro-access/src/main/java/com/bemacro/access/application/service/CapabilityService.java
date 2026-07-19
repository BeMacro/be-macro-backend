package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.valueobject.CapabilityKey;
import com.bemacro.access.presentation.dto.CapabilityResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CapabilityService {

    private final AccessCapabilityRepository capabilityRepository;

    public List<CapabilityResponse> getAllCapabilities() {
        return capabilityRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private CapabilityResponse toResponse(Capability capability) {
        CapabilityKey capabilityKey = CapabilityKey.fromKey(capability.getKey());
        String moduleScope = capabilityKey != null ? capabilityKey.getModuleScope().name() : null;
        return new CapabilityResponse(capability.getId(), capability.getKey(), capability.getName(),
                capability.getResourceType(), capability.getAction(), capability.getDescription(),
                capability.getStatus().name(), moduleScope);
    }
}
