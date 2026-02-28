package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraAnalysisDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraMetricSnapshotJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DoraMetricSnapshotRepositoryAdapter implements DoraMetricSnapshotRepository {

    private final DoraMetricSnapshotJpaRepository jpaRepository;
    private final DoraAnalysisDataAccessMapper mapper;

    @Override
    public DoraMetricSnapshot save(DoraMetricSnapshot snapshot) {
        var jpa = mapper.toSnapshotJpaEntity(snapshot);
        var saved = jpaRepository.save(jpa);
        return mapper.toSnapshotDomain(saved);
    }

    @Override
    public Optional<DoraMetricSnapshot> findLatestByAnalysisId(UUID analysisId) {
        return jpaRepository.findFirstByDoraAnalysisIdOrderByCalculatedAtDesc(analysisId).map(mapper::toSnapshotDomain);
    }

    @Override
    public List<DoraMetricSnapshot> findByAnalysisIdAndPeriodBetween(UUID analysisId, Instant start, Instant end) {
        return mapper.toSnapshotDomainList(jpaRepository.findByDoraAnalysisIdAndPeriodBetween(analysisId, start, end));
    }

    @Override
    public Optional<DoraMetricSnapshot> findByAnalysisIdAndPeriod(UUID analysisId, Instant periodStart, Instant periodEnd) {
        return jpaRepository.findByDoraAnalysisIdAndPeriodStartAndPeriodEnd(analysisId, periodStart, periodEnd)
                .map(mapper::toSnapshotDomain);
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByDoraAnalysisId(analysisId);
    }
}
