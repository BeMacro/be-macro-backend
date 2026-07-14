package com.bemacro.bottleneck.infrastructure.adapter.persistence.repository;

import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.CompositeRuleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CompositeRuleJpaRepository extends JpaRepository<CompositeRuleJpaEntity, UUID> {

    List<CompositeRuleJpaEntity> findByEnabled(boolean enabled);

    boolean existsByName(String name);
}
