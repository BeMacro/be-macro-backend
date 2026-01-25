package com.bemacro.settings.infrastructure.adapter.persistence.adapter;

import com.bemacro.settings.application.port.output.CompositeRuleRepository;
import com.bemacro.settings.domain.entity.CompositeRule;
import com.bemacro.settings.infrastructure.adapter.persistence.repository.CompositeRuleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompositeRuleRepositoryAdapter implements CompositeRuleRepository {

    private final CompositeRuleJpaRepository jpaRepository;

    @Override
    public CompositeRule save(CompositeRule rule) {
        return jpaRepository.save(rule);
    }

    @Override
    public Optional<CompositeRule> findById(UUID id) {
        return jpaRepository.findByIdWithGroups(id);
    }

    @Override
    public List<CompositeRule> findAll() {
        return jpaRepository.findAll();
    }

    @Override
    public List<CompositeRule> findByEnabled(boolean enabled) {
        return jpaRepository.findByEnabled(enabled);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }
}
