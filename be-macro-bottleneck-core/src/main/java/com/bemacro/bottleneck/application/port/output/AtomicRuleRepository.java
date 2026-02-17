package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.entity.AtomicRule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository port for AtomicRule persistence.
 */
public interface AtomicRuleRepository {

    AtomicRule save(AtomicRule rule);

    Optional<AtomicRule> findById(UUID id);

    Optional<AtomicRule> findByCode(String code);

    List<AtomicRule> findAll();

    List<AtomicRule> findByEnabledByDefault(boolean enabledByDefault);

    List<AtomicRule> findByDomain(String domain);

    boolean existsByCode(String code);

    void deleteById(UUID id);
}
