package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.entity.CompositeRule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository port for CompositeRule persistence.
 */
public interface CompositeRuleRepository {

    CompositeRule save(CompositeRule rule);

    Optional<CompositeRule> findById(UUID id);

    List<CompositeRule> findAll();

    List<CompositeRule> findByEnabled(boolean enabled);

    List<CompositeRule> findByDomain(String domain);

    boolean existsByNameAndDomain(String name, String domain);

    boolean existsById(UUID id);

    void deleteById(UUID id);
}
