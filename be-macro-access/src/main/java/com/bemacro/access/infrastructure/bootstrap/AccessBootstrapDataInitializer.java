package com.bemacro.access.infrastructure.bootstrap;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.valueobject.CapabilityKey;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccessBootstrapDataInitializer implements CommandLineRunner {

    private final AccessCapabilityRepository capabilityRepository;
    private final AccessRoleRepository roleRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (capabilityRepository.findAll().isEmpty()) {
            seedCapabilities();
        }
        if (roleRepository.findSystemRoles().isEmpty()) {
            seedSystemRoles();
        }
    }

    private void seedCapabilities() {
        for (CapabilityKey key : CapabilityKey.values()) {
            com.bemacro.access.domain.entity.Capability cap = new com.bemacro.access.domain.entity.Capability();
            cap.setKey(key.key());
            cap.setName(formatName(key.key()));
            cap.setDescription(formatDescription(key.key()));
            cap.setResourceType(key.key().contains(".") ? key.key().split("\\.")[0] : "unknown");
            cap.setAction(key.key().contains(".") ? key.key().split("\\.")[1] : key.key());
            cap.setStatus("ACTIVE");
            capabilityRepository.save(cap);
        }
        log.info("Seeded {} capabilities", CapabilityKey.values().length);
    }

    private void seedSystemRoles() {
        createRole("System Admin", "Full platform access across all organizations", true,
                null, null, VisibilityScope.FULL_TREE,
                CapabilityKey.values());
        
        log.info("Seeded System Admin role only — other roles created by users");
    }

    private void createRole(String name, String description, boolean systemRole,
                            Integer scopeMin, Integer scopeMax,
                            VisibilityScope visibilityScope, CapabilityKey... keys) {
        Role role = new Role();
        role.setName(name);
        role.setDescription(description);
        role.setSystemRole(systemRole);
        role.setStatus("ACTIVE");
        role.setHierarchyScopeMin(scopeMin);
        role.setHierarchyScopeMax(scopeMax);
        role.setVisibilityScope(visibilityScope);

        Role saved = roleRepository.save(role);

        List<UUID> capabilityIds = List.of(keys).stream()
                .map(k -> capabilityRepository.findByKey(k.key()))
                .filter(java.util.Optional::isPresent)
                .map(cap -> cap.get().getId())
                .toList();

        roleRepository.setRoleCapabilities(saved.getId(), capabilityIds);
    }

    private String formatName(String key) {
        String[] parts = key.replace("_", " ").split("\\.");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0)))
                  .append(part.substring(1).toLowerCase()).append(" ");
            }
        }
        return sb.toString().trim();
    }

    private String formatDescription(String key) {
        return "Permission to " + key.replace(".", " ").replace("_", " ");
    }
}