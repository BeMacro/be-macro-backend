package com.bemacro.settings.infrastructure.adapter.persistence.repository;

import com.bemacro.settings.domain.entity.AtomicRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AtomicRuleJpaRepository extends JpaRepository<AtomicRule, UUID> {

    Optional<AtomicRule> findByCode(String code);

    List<AtomicRule> findByEnabledByDefault(boolean enabledByDefault);

    boolean existsByCode(String code);
}
