package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisRuleConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisRuleConfigRepositoryAdapter implements DevelopmentAnalysisRuleConfigRepository {

    private final DevelopmentAnalysisRuleConfigJpaRepository jpaRepository;

    @Override
    public DevelopmentAnalysisRuleConfig save(DevelopmentAnalysisRuleConfig config) {
        return jpaRepository.save(config);
    }

    @Override
    public List<DevelopmentAnalysisRuleConfig> saveAll(List<DevelopmentAnalysisRuleConfig> configs) {
        return jpaRepository.saveAll(configs);
    }

    @Override
    public List<DevelopmentAnalysisRuleConfig> findByDevelopmentAnalysisId(UUID analysisId) {
        return jpaRepository.findByDevelopmentAnalysisId(analysisId);
    }

    @Override
    public void deleteByDevelopmentAnalysisId(UUID analysisId) {
        jpaRepository.deleteByDevelopmentAnalysisId(analysisId);
    }
}
