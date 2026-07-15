package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.CapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CapabilityJpaRepository extends JpaRepository<CapabilityJpaEntity, UUID> {

    Optional<CapabilityJpaEntity> findByKey(String key);
}
