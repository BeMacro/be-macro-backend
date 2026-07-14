package com.bemacro.bottleneck.infrastructure.adapter.persistence.repository;

import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.AtomicRuleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AtomicRuleJpaRepository extends JpaRepository<AtomicRuleJpaEntity, UUID> {

    Optional<AtomicRuleJpaEntity> findByCode(String code);

    List<AtomicRuleJpaEntity> findByEnabledByDefault(boolean enabledByDefault);

    List<AtomicRuleJpaEntity> findByDomain(String domain);

    boolean existsByCode(String code);
}
