package com.bemacro.organization.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.organization.application.port.output.UserRepository;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.domain.exception.IdentityAlreadyExistsException;
import com.bemacro.organization.domain.exception.UserAlreadyExistsException;
import com.bemacro.organization.domain.exception.UserNotFoundException;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import com.bemacro.organization.presentation.dto.UpdateUserRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public User create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(request.email());
        }
        
        validateIdentities(request.identities());
        
        User user = new User();
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setAvatarUrl(request.avatarUrl());
        user.setRole(request.role());
        user.setEmploymentType(request.employmentType());
        user.setVendorName(request.vendorName());
        user.setStatus(UserStatus.ACTIVE);
        user.getIdentities().addAll(request.identities());
        
        return userRepository.save(user);
    }

    private void validateIdentities(Set<String> identities) {
        if (identities == null || identities.isEmpty()) {
            return;
        }
        
        for (String identity : identities) {
            if (userRepository.existsByIdentity(identity)) {
                throw new IdentityAlreadyExistsException(identity);
            }
        }
    }

    private void validateIdentitiesForUpdate(Set<String> identities, UUID excludeUserId) {
        if (identities == null || identities.isEmpty()) {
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
        
        return userRepository.save(user);
    }

    public void delete(UUID id) {
        User user = findById(id);
        userRepository.deleteById(user.getId());
    }
}
