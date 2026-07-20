package com.bemacro.dora.application.port.output;

import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;

import java.util.List;
import java.util.UUID;

public interface DoraEnvironmentConfigRepository {

    List<DoraEnvironmentConfig> findByDoraAnalysisId(UUID doraAnalysisId);

    List<DoraEnvironmentConfig> findByDoraAnalysisIdAndIsProductionTrue(UUID doraAnalysisId);

    List<DoraEnvironmentConfig> findByDoraAnalysisIdAndEnabledTrue(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);

    DoraEnvironmentConfig save(DoraEnvironmentConfig config);

    List<DoraEnvironmentConfig> saveAll(List<DoraEnvironmentConfig> configs);
}