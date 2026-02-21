package com.bemacro.dora.domain.port.output;

import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoraAnalysisRepository {
    DoraAnalysis save(DoraAnalysis analysis);
    Optional<DoraAnalysis> findById(UUID id);
    List<DoraAnalysis> findAll();
    void deleteById(UUID id);
    List<DoraAnalysis> findReadyForSync(Instant now);
    List<DoraAnalysis> findByStatus(DoraAnalysisStatus status);
    List<DoraAnalysis> findStaleRunning(Instant staleThreshold);
}
