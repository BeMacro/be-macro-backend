package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.AtomicRuleRepository;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.mapper.BottleneckDataAccessMapper;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.repository.AtomicRuleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AtomicRuleRepositoryAdapter implements AtomicRuleRepository {

    private final AtomicRuleJpaRepository jpaRepository;
    private final BottleneckDataAccessMapper mapper;

    @Override
    public AtomicRule save(AtomicRule rule) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(rule)));
    }

    @Override
    public Optional<AtomicRule> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<AtomicRule> findByCode(String code) {
        return jpaRepository.findByCode(code).map(mapper::toDomain);
    }

    @Override
    public List<AtomicRule> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AtomicRule> findByEnabledByDefault(boolean enabledByDefault) {
        return jpaRepository.findByEnabledByDefault(enabledByDefault).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AtomicRule> findByDomain(String domain) {
        return jpaRepository.findByDomain(domain).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCode(code);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
