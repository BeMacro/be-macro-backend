package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.EmploymentType;
import com.bemacro.organization.domain.enums.Role;
import com.bemacro.organization.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    String fullName,
    String avatarUrl,
    Role role,
    EmploymentType employmentType,
    String vendorName,
    UserStatus status,
    Set<String> identities,
    Instant lastLoginAt,
    String temporaryPassword
) {
    public UserResponse withTemporaryPassword(String temporaryPassword) {
        return new UserResponse(id, email, fullName, avatarUrl, role, employmentType, vendorName, status, identities, lastLoginAt, temporaryPassword);
    }
}
