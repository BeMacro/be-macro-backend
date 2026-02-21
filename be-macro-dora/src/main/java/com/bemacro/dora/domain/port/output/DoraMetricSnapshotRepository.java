package com.bemacro.dora.domain.port.output;

import com.bemacro.dora.domain.entity.DoraMetricSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoraMetricSnapshotRepository {
    DoraMetricSnapshot save(DoraMetricSnapshot snapshot);
    Optional<DoraMetricSnapshot> findLatestByAnalysisId(UUID analysisId);
    List<DoraMetricSnapshot> findByAnalysisIdAndPeriodBetween(UUID analysisId, Instant start, Instant end);
    Optional<DoraMetricSnapshot> findByAnalysisIdAndPeriod(UUID analysisId, Instant periodStart, Instant periodEnd);
    void deleteByAnalysisId(UUID analysisId);
}
