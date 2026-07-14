package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.CompositeRuleRepository;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.CompositeRuleJpaEntity;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.mapper.BottleneckDataAccessMapper;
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
    private final BottleneckDataAccessMapper mapper;

    @Override
    public CompositeRule save(CompositeRule rule) {
        CompositeRuleJpaEntity jpaEntity = mapper.toJpaEntityWithRelations(rule);
        CompositeRuleJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<CompositeRule> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<CompositeRule> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<CompositeRule> findByEnabled(boolean enabled) {
        return jpaRepository.findByEnabled(enabled).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByName(String name) {
        return jpaRepository.existsByName(name);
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
