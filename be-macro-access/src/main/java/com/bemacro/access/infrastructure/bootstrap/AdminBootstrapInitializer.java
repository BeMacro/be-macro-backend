package com.bemacro.access.infrastructure.bootstrap;

import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.service.RoleAssignmentService;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.organization.application.dto.UserCreationResult;
import com.bemacro.organization.application.port.output.UserRepository;
import com.bemacro.organization.application.service.UserService;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.EmploymentType;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class AdminBootstrapInitializer implements CommandLineRunner {

    private static final String SYSTEM_ADMIN_ROLE_NAME = "System Admin";
    private static final String PRINCIPAL_USER = "USER";
    private static final String SCOPE_GLOBAL = "GLOBAL";

    private final UserService userService;
    private final UserRepository userRepository;
    private final AccessRoleRepository roleRepository;
    private final RoleAssignmentService roleAssignmentService;

    @Value("${bootstrap.admin.email:}")
    private String bootstrapAdminEmail;

    @Value("${bootstrap.admin.name:System Admin}")
    private String bootstrapAdminName;

    @Override
    @Transactional
    public void run(String... args) {
        if (StringUtils.isBlank(bootstrapAdminEmail)) {
            log.info("BOOTSTRAP_ADMIN_EMAIL not set — skipping admin bootstrap");
            return;
        }

        User user;
        String temporaryPassword = null;

        Optional<User> existing = userRepository.findByEmail(bootstrapAdminEmail);
        if (existing.isPresent()) {
            user = existing.get();
        } else {
            CreateUserRequest request = new CreateUserRequest(
                    bootstrapAdminEmail,
                    bootstrapAdminName,
                    null,
                    com.bemacro.organization.domain.enums.Role.ADMIN,
                    EmploymentType.FULL_TIME,
                    null,
                    Set.of()
            );

            UserCreationResult result = userService.create(request);
            user = result.user();
            temporaryPassword = result.temporaryPassword();
        }

        List<Role> systemRoles = roleRepository.findSystemRoles();
        Role systemAdminRole = systemRoles.stream()
                .filter(role -> SYSTEM_ADMIN_ROLE_NAME.equals(role.getName()))
                .findFirst()
                .orElse(null);

        if (Objects.isNull(systemAdminRole)) {
            log.error("System Admin role not found — cannot assign bootstrap admin {}. Was AccessBootstrapDataInitializer run?", bootstrapAdminEmail);
            return;
        }

        boolean hasSystemAdmin = roleAssignmentService.findByPrincipal(PRINCIPAL_USER, user.getId()).stream()
                .anyMatch(a -> a.getRoleId().equals(systemAdminRole.getId()));

        if (hasSystemAdmin) {
            log.info("Bootstrap admin {} already has System Admin role — skipping", bootstrapAdminEmail);
            return;
        }

        roleAssignmentService.assign(systemAdminRole.getId(), PRINCIPAL_USER, user.getId(), SCOPE_GLOBAL, null, user.getId());

        if (Objects.nonNull(temporaryPassword)) {
            log.debug("Bootstrap admin created: email={} temporaryPassword={} — change this password on first login", bootstrapAdminEmail, temporaryPassword);
        } else {
            log.info("Bootstrap admin {} assigned System Admin role (user already existed)", bootstrapAdminEmail);
        }
    }
}
