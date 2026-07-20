package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.application.port.output.DoraEnvironmentConfigRepository;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraEnvironmentConfigDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DoraEnvironmentConfigRepositoryAdapter implements DoraEnvironmentConfigRepository {

    private final DoraEnvironmentConfigJpaRepository jpaRepository;
    private final DoraEnvironmentConfigDataAccessMapper mapper;

    @Override
    public List<DoraEnvironmentConfig> findByDoraAnalysisId(UUID doraAnalysisId) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisId(doraAnalysisId));
    }

    @Override
    public List<DoraEnvironmentConfig> findByDoraAnalysisIdAndIsProductionTrue(UUID doraAnalysisId) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndIsProductionTrue(doraAnalysisId));
    }

    @Override
    public List<DoraEnvironmentConfig> findByDoraAnalysisIdAndEnabledTrue(UUID doraAnalysisId) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndEnabledTrue(doraAnalysisId));
    }

    @Override
    public void deleteByDoraAnalysisId(UUID doraAnalysisId) {
        jpaRepository.deleteByDoraAnalysisId(doraAnalysisId);
    }

    @Override
    public DoraEnvironmentConfig save(DoraEnvironmentConfig config) {
        var jpa = mapper.toJpaEntity(config);
        var saved = jpaRepository.save(jpa);
        return mapper.toDomainEntity(saved);
    }

    @Override
    public List<DoraEnvironmentConfig> saveAll(List<DoraEnvironmentConfig> configs) {
        var saved = jpaRepository.saveAll(mapper.toJpaEntityList(configs));
        return mapper.toDomainList(saved);
    }
}