package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.EmploymentType;
import com.bemacro.organization.domain.enums.Role;
import com.bemacro.organization.domain.enums.UserStatus;

import java.util.Set;

public record CreateUserRequest(
    String email,
    String fullName,
    String avatarUrl,
    Role role,
    EmploymentType employmentType,
    String vendorName,
    Set<String> identities
) {
    public CreateUserRequest {
        if (role == null) role = Role.MEMBER;
        if (employmentType == null) employmentType = EmploymentType.FULL_TIME;
        if (identities == null) identities = Set.of();
    }
}
