package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.CompositeRuleRepository;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.repository.CompositeRuleJpaRepository;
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
        return jpaRepository.findById(id);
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
    public List<CompositeRule> findByDomain(String domain) {
        return jpaRepository.findByDomain(domain);
    }

    @Override
    public boolean existsByNameAndDomain(String name, String domain) {
        return jpaRepository.existsByNameAndDomain(name, domain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
