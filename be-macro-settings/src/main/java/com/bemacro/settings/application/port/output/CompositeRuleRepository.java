package com.bemacro.settings.application.port.output;

import com.bemacro.settings.domain.entity.CompositeRule;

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

    void deleteById(UUID id);

    boolean existsById(UUID id);
}
