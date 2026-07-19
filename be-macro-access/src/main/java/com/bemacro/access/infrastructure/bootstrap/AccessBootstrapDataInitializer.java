package com.bemacro.access.infrastructure.bootstrap;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.enums.CapabilityStatus;
import com.bemacro.access.domain.enums.RoleStatus;
import com.bemacro.access.domain.valueobject.CapabilityKey;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class AccessBootstrapDataInitializer implements CommandLineRunner {

    private static final String SYSTEM_ADMIN_ROLE_NAME = "System Admin";

    /**
     * Old capability key -> new CapabilityKey enum entry, for keys renamed as part of the
     * granular-taxonomy pass. Updating the existing row in place (instead of letting
     * seedMissingCapabilities insert a new row) preserves the row's id, so any existing
     * role_capabilities grants survive the rename. Becomes a permanent no-op once the old
     * key no longer exists in the DB.
     */
    private static final Map<String, CapabilityKey> CAPABILITY_KEY_RENAMES = Map.ofEntries(
            Map.entry("settings.view", CapabilityKey.SETTINGS_WORK_SCHEDULE_VIEW),
            Map.entry("settings.manage", CapabilityKey.SETTINGS_WORK_SCHEDULE_MANAGE),
            Map.entry("role.manage", CapabilityKey.ACCESS_ROLE_MANAGE),
            Map.entry("module.dora.view", CapabilityKey.DORA_VIEW),
            Map.entry("module.dora.manage", CapabilityKey.DORA_MANAGE),
            Map.entry("module.bottleneck.view", CapabilityKey.BOTTLENECK_VIEW),
            Map.entry("module.git.view", CapabilityKey.GIT_VIEW),
            Map.entry("module.specification.view", CapabilityKey.SPECIFICATION_VIEW)
    );

    private final AccessCapabilityRepository capabilityRepository;
    private final AccessRoleRepository roleRepository;

    @Override
    @Transactional
    public void run(String... args) {
        capabilityRepository.backfillMissingVersions();
        renameCapabilityKeys();
        seedMissingCapabilities();
        ensureSystemAdminRoleHasAllCapabilities();
    }

    /** Renames capability rows still using an old key string in place, preserving their id and existing role grants. */
    private void renameCapabilityKeys() {
        int renamedCount = 0;
        for (Map.Entry<String, CapabilityKey> rename : CAPABILITY_KEY_RENAMES.entrySet()) {
            Capability cap = capabilityRepository.findByKey(rename.getKey()).orElse(null);
            if (cap == null) continue;

            CapabilityKey newKey = rename.getValue();
            cap.setKey(newKey.key());
            cap.setName(formatName(newKey.key()));
            cap.setDescription(formatDescription(newKey.key()));
            cap.setResourceType(newKey.getModuleScope().name());
            cap.setAction(extractAction(newKey.key()));
            capabilityRepository.save(cap);
            renamedCount++;
        }
        if (renamedCount > 0) {
            log.info("Renamed {} capability keys to the granular taxonomy", renamedCount);
        }
    }

    /** Adds any CapabilityKey enum entries not yet present in the DB — keeps the catalog in sync as the enum grows, instead of only seeding once when the table is empty. */
    private void seedMissingCapabilities() {
        Set<String> existingKeys = capabilityRepository.findAll().stream()
                .map(Capability::getKey)
                .collect(Collectors.toSet());

        int seededCount = 0;
        for (CapabilityKey key : CapabilityKey.values()) {
            if (existingKeys.contains(key.key())) continue;

            Capability cap = new Capability();
            cap.setKey(key.key());
            cap.setName(formatName(key.key()));
            cap.setDescription(formatDescription(key.key()));
            cap.setResourceType(key.getModuleScope().name());
            cap.setAction(extractAction(key.key()));
            cap.setStatus(CapabilityStatus.ACTIVE);
            capabilityRepository.save(cap);
            seededCount++;
        }
        if (seededCount > 0) {
            log.info("Seeded {} new capabilities", seededCount);
        }
    }

    private String extractAction(String key) {
        return key.contains(".") ? key.substring(key.lastIndexOf('.') + 1) : key;
    }

    /** Ensures the System Admin role exists and always grants every capability — re-synced on every startup so newly added capabilities aren't silently missing from it. */
    private void ensureSystemAdminRoleHasAllCapabilities() {
        Role systemAdminRole = roleRepository.findSystemRoles().stream()
                .filter(role -> SYSTEM_ADMIN_ROLE_NAME.equals(role.getName()))
                .findFirst()
                .orElseGet(this::createSystemAdminRole);

        List<UUID> allCapabilityIds = capabilityRepository.findAll().stream()
                .map(Capability::getId)
                .toList();

        roleRepository.setRoleCapabilities(systemAdminRole.getId(), allCapabilityIds);
    }

    private Role createSystemAdminRole() {
        Role role = new Role();
        role.setName(SYSTEM_ADMIN_ROLE_NAME);
        role.setDescription("Full platform access across all organizations");
        role.setSystemRole(true);
        role.setStatus(RoleStatus.ACTIVE);
        role.setVisibilityScope(VisibilityScope.FULL_TREE);

        Role saved = roleRepository.save(role);
        log.info("Seeded System Admin role");
        return saved;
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