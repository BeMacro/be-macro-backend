package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.infrastructure.adapter.persistence.entity.DevelopmentAnalysisRuleConfigJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.DevelopmentAnalysisDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisRuleConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisRuleConfigRepositoryAdapter implements DevelopmentAnalysisRuleConfigRepository {

    private final DevelopmentAnalysisRuleConfigJpaRepository jpaRepository;
    private final DevelopmentAnalysisDataAccessMapper mapper;

    @Override
    public DevelopmentAnalysisRuleConfig save(DevelopmentAnalysisRuleConfig config) {
        DevelopmentAnalysisRuleConfigJpaEntity jpaEntity = mapper.toJpaEntity(config);
        DevelopmentAnalysisRuleConfigJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public List<DevelopmentAnalysisRuleConfig> saveAll(List<DevelopmentAnalysisRuleConfig> configs) {
        List<DevelopmentAnalysisRuleConfigJpaEntity> jpaEntities = configs.stream()
                .map(mapper::toJpaEntity)
                .toList();
        List<DevelopmentAnalysisRuleConfigJpaEntity> saved = jpaRepository.saveAll(jpaEntities);
        return saved.stream().map(mapper::toDomain).toList();
    }

    @Override
    public void deleteByDevelopmentAnalysisId(UUID analysisId) {
        jpaRepository.deleteByDevelopmentAnalysisId(analysisId);
    }
}