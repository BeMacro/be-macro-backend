package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.organization.domain.enums.EmploymentType;
import com.bemacro.organization.domain.enums.Role;
import com.bemacro.organization.domain.enums.UserStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
public class UserJpaEntity extends BaseEntity {

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role = Role.MEMBER;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false)
    private EmploymentType employmentType = EmploymentType.FULL_TIME;

    @Column(name = "vendor_name")
    private String vendorName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status = UserStatus.ACTIVE;

    @ElementCollection
    @CollectionTable(
        name = "user_identities",
        joinColumns = @JoinColumn(name = "user_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"identity"})
    )
    @Column(name = "identity")
    private Set<String> identities = new HashSet<>();

    @Column(name = "keycloak_subject", unique = true)
    private String keycloakSubject;

    @Column(name = "provisioning_status")
    private String provisioningStatus;

    @Column(name = "source")
    private String source;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;
}
