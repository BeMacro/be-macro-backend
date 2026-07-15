package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleCapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoleCapabilityJpaRepository extends JpaRepository<RoleCapabilityJpaEntity, UUID> {

    List<RoleCapabilityJpaEntity> findByRoleId(UUID roleId);

    void deleteByRoleId(UUID roleId);
}