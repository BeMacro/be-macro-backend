package com.bemacro.access.infrastructure.adapter.persistence.mapper;

import com.bemacro.access.domain.entity.AuthorizationPolicySet;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.infrastructure.adapter.persistence.entity.AuthorizationPolicySetJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.AuthorizationRuleJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.CapabilityJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleAssignmentJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleJpaEntity;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface AccessDataAccessMapper {

    Capability toDomain(CapabilityJpaEntity entity);

    CapabilityJpaEntity toJpaEntity(Capability domain);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateJpaEntityFromDomain(Capability domain, @MappingTarget CapabilityJpaEntity entity);

    Role toDomain(RoleJpaEntity entity);

    RoleJpaEntity toJpaEntity(Role domain);

    default VisibilityScope mapVisibility(String value) {
        return value != null ? VisibilityScope.valueOf(value) : VisibilityScope.DESCENDANTS;
    }

    default String mapVisibility(VisibilityScope value) {
        return value != null ? value.name() : VisibilityScope.DESCENDANTS.name();
    }

    RoleAssignment toDomain(RoleAssignmentJpaEntity entity);

    RoleAssignmentJpaEntity toJpaEntity(RoleAssignment domain);

    AuthorizationPolicySet toDomain(AuthorizationPolicySetJpaEntity entity);

    AuthorizationPolicySetJpaEntity toJpaEntity(AuthorizationPolicySet domain);

    AuthorizationRule toDomain(AuthorizationRuleJpaEntity entity);

    AuthorizationRuleJpaEntity toJpaEntity(AuthorizationRule domain);
}
