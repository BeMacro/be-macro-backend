package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.application.port.output.DoraAnalysisDevelopmentLinkRepository;
import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraAnalysisDevelopmentLinkDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraAnalysisDevelopmentLinkJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DoraAnalysisDevelopmentLinkRepositoryAdapter implements DoraAnalysisDevelopmentLinkRepository {

    private final DoraAnalysisDevelopmentLinkJpaRepository jpaRepository;
    private final DoraAnalysisDevelopmentLinkDataAccessMapper mapper;

    @Override
    public List<DoraAnalysisDevelopmentLink> findByDoraAnalysisId(UUID doraAnalysisId) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisId(doraAnalysisId));
    }

    @Override
    public void deleteByDoraAnalysisId(UUID doraAnalysisId) {
        jpaRepository.deleteByDoraAnalysisId(doraAnalysisId);
    }

    @Override
    public void deleteByDoraAnalysisIdAndDevelopmentAnalysisId(UUID doraAnalysisId, UUID developmentAnalysisId) {
        jpaRepository.deleteByDoraAnalysisIdAndDevelopmentAnalysisId(doraAnalysisId, developmentAnalysisId);
    }

    @Override
    public DoraAnalysisDevelopmentLink save(DoraAnalysisDevelopmentLink link) {
        var jpa = mapper.toJpaEntity(link);
        var saved = jpaRepository.save(jpa);
        return mapper.toDomainEntity(saved);
    }

    @Override
    public List<DoraAnalysisDevelopmentLink> saveAll(List<DoraAnalysisDevelopmentLink> links) {
        var saved = jpaRepository.saveAll(mapper.toJpaEntityList(links));
        return mapper.toDomainList(saved);
    }
}