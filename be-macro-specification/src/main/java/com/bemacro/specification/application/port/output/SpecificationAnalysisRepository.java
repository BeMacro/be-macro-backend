package com.bemacro.specification.application.port.output;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpecificationAnalysisRepository {

    SpecificationAnalysis save(SpecificationAnalysis analysis);

    Optional<SpecificationAnalysis> findById(UUID id);

    List<SpecificationAnalysis> findAll();

    List<SpecificationAnalysis> findByDatasourceId(UUID datasourceId);

    List<SpecificationAnalysis> findByStatus(AnalysisStatus status);

    List<SpecificationAnalysis> findByPlatform(AnalysisPlatform platform);

    List<SpecificationAnalysis> findByDatasourceIdAndStatus(UUID datasourceId, AnalysisStatus status);

    List<SpecificationAnalysis> findAnalysesDueForSync(Instant now);

    List<SpecificationAnalysis> findAnalysesDueForReanalysis(Instant threshold);

    long countByStatus(AnalysisStatus status);

    boolean existsByDatasourceIdAndProjectKey(UUID datasourceId, String projectKey);

    boolean existsById(UUID id);

    void deleteById(UUID id);
}
