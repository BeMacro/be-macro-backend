package com.bemacro.organization.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.KeycloakUserProvisioningPort;
import com.bemacro.organization.application.dto.UserCreationResult;
import com.bemacro.organization.application.port.output.UserRepository;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.domain.exception.IdentityAlreadyExistsException;
import com.bemacro.organization.domain.exception.OrganizationErrorCode;
import com.bemacro.organization.domain.exception.UserAlreadyExistsException;
import com.bemacro.organization.domain.exception.UserNotFoundException;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import com.bemacro.organization.presentation.dto.UpdateUserRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private static final String TEMPORARY_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%";
    private static final int TEMPORARY_PASSWORD_LENGTH = 16;

    private final UserRepository userRepository;
    private final KeycloakUserProvisioningPort keycloakUserProvisioningPort;

    public UserCreationResult create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(request.email());
        }

        validateIdentities(request.identities());

        String temporaryPassword = generateTemporaryPassword();
        String keycloakSubject = provisionKeycloakUser(request.email(), request.fullName(), temporaryPassword);

        User user = new User();
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setAvatarUrl(request.avatarUrl());
        user.setRole(request.role());
        user.setEmploymentType(request.employmentType());
        user.setVendorName(request.vendorName());
        user.setStatus(UserStatus.ACTIVE);
        user.getIdentities().addAll(request.identities());
        user.setKeycloakSubject(keycloakSubject);
        user.setProvisioningStatus("PROVISIONED");
        user.setSource("admin-created");

        User saved;
        try {
            saved = userRepository.save(user);
        } catch (RuntimeException persistenceException) {
            log.error("Local persistence failed after Keycloak provisioning, rolling back keycloakSubject={}", keycloakSubject, persistenceException);
            keycloakUserProvisioningPort.deleteUser(keycloakSubject);
            throw persistenceException;
        }

        return new UserCreationResult(saved, temporaryPassword);
    }

    private String provisionKeycloakUser(String email, String displayName, String temporaryPassword) {
        String keycloakSubject = keycloakUserProvisioningPort.createUser(email, displayName);
        Assert.notBlank(keycloakSubject, OrganizationErrorCode.KEYCLOAK_PROVISIONING_FAILED, "organization.error.keycloakProvisioningFailed");

        try {
            keycloakUserProvisioningPort.setTemporaryPassword(keycloakSubject, temporaryPassword);
        } catch (RuntimeException keycloakException) {
            log.error("Failed to set temporary password for keycloakSubject={}, rolling back", keycloakSubject, keycloakException);
            keycloakUserProvisioningPort.deleteUser(keycloakSubject);
            throw new BusinessException(OrganizationErrorCode.KEYCLOAK_PROVISIONING_FAILED, "organization.error.keycloakProvisioningFailed");
        }

        return keycloakSubject;
    }

    private String generateTemporaryPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder(TEMPORARY_PASSWORD_LENGTH);
        for (int i = 0; i < TEMPORARY_PASSWORD_LENGTH; i++) {
            password.append(TEMPORARY_PASSWORD_CHARS.charAt(random.nextInt(TEMPORARY_PASSWORD_CHARS.length())));
        }
        return password.toString();
    }

    private void validateIdentities(Set<String> identities) {
        if (CollectionUtils.isEmpty(identities)) {
            return;
        }
        
        for (String identity : identities) {
            if (userRepository.existsByIdentity(identity)) {
                throw new IdentityAlreadyExistsException(identity);
            }
        }
    }

    private void validateIdentitiesForUpdate(Set<String> identities, UUID excludeUserId) {
        if (CollectionUtils.isEmpty(identities)) {
            return;
        }
        
        for (String identity : identities) {
            userRepository.findByIdentity(identity).ifPresent(existingUser -> {
                if (!existingUser.getId().equals(excludeUserId)) {
                    throw new IdentityAlreadyExistsException(identity);
                }
            });
        }
    }

    @Transactional(readOnly = true)
    public User findById(UUID id) {
        return Assert.requirePresent(userRepository.findById(id), ErrorCode.NOT_FOUND, "error.userNotFound", id);
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return Assert.requirePresent(userRepository.findByEmail(email), ErrorCode.NOT_FOUND, "error.userNotFound", email);
    }

    @Transactional(readOnly = true)
    public User findByIdentity(String identity) {
        return Assert.requirePresent(userRepository.findByIdentity(identity), ErrorCode.NOT_FOUND, "error.userNotFound", identity);
    }

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<User> findByStatus(UserStatus status) {
        return userRepository.findByStatus(status);
    }

    public User update(UUID id, UpdateUserRequest request) {
        User user = findById(id);
        UserStatus previousStatus = user.getStatus();

        if (request.fullName() != null) {
            user.setFullName(request.fullName());
        }
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl());
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.employmentType() != null) {
            user.setEmploymentType(request.employmentType());
        }
        if (request.vendorName() != null) {
            user.setVendorName(request.vendorName());
        }
        if (request.status() != null) {
            user.setStatus(request.status());
        }
        if (request.identities() != null) {
            validateIdentitiesForUpdate(request.identities(), id);
            user.getIdentities().clear();
            user.getIdentities().addAll(request.identities());
        }

        boolean statusChanged = user.getStatus() != previousStatus && StringUtils.isNotBlank(user.getKeycloakSubject());

        // Apply the Keycloak-side status change BEFORE the local save (mirrors create()'s
        // Keycloak-first + compensate-on-DB-failure pattern) — the previous order (DB save
        // first, then Keycloak) meant that if the Keycloak call succeeded but something
        // later in the same transaction then failed and rolled back the DB, the local
        // status would revert while Keycloak's (already applied, non-transactional) side
        // stayed changed, leaving the two permanently out of sync.
        if (statusChanged) {
            applyKeycloakStatus(user.getKeycloakSubject(), user.getStatus());
        }

        try {
            return userRepository.save(user);
        } catch (RuntimeException persistenceException) {
            if (statusChanged) {
                log.error("Local persistence failed after Keycloak status change, reverting keycloakSubject={} to {}",
                        user.getKeycloakSubject(), previousStatus, persistenceException);
                applyKeycloakStatus(user.getKeycloakSubject(), previousStatus);
            }
            throw persistenceException;
        }
    }

    private void applyKeycloakStatus(String keycloakSubject, UserStatus targetStatus) {
        if (targetStatus == UserStatus.INACTIVE) {
            keycloakUserProvisioningPort.disableUser(keycloakSubject);
        } else if (targetStatus == UserStatus.ACTIVE) {
            keycloakUserProvisioningPort.enableUser(keycloakSubject);
        }
    }

    public String resetPassword(UUID id) {
        User user = findById(id);
        Assert.notBlank(user.getKeycloakSubject(), OrganizationErrorCode.KEYCLOAK_PROVISIONING_FAILED, "organization.error.keycloakProvisioningFailed");

        String temporaryPassword = generateTemporaryPassword();
        keycloakUserProvisioningPort.setTemporaryPassword(user.getKeycloakSubject(), temporaryPassword);
        return temporaryPassword;
    }

    public void delete(UUID id) {
        User user = findById(id);
        userRepository.deleteById(user.getId());
        if (StringUtils.isNotBlank(user.getKeycloakSubject())) {
            keycloakUserProvisioningPort.deleteUser(user.getKeycloakSubject());
        }
    }
}
