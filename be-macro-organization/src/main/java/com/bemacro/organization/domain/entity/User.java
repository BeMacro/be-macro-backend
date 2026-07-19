package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.EmploymentType;
import com.bemacro.organization.domain.enums.Role;
import com.bemacro.organization.domain.enums.UserStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class User {

    private UUID id;

    private String email;

    private String fullName;

    private String avatarUrl;

    private Role role = Role.MEMBER;

    private EmploymentType employmentType = EmploymentType.FULL_TIME;

    private String vendorName;

    private UserStatus status = UserStatus.ACTIVE;

    private Set<String> identities = new HashSet<>();

    private String keycloakSubject;

    private String provisioningStatus;

    private String source;

    private Instant lastLoginAt;
}
