package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface for DevelopmentAnalysisRuleConfig.
 */
public interface DevelopmentAnalysisRuleConfigRepository {
    DevelopmentAnalysisRuleConfig save(DevelopmentAnalysisRuleConfig config);
    List<DevelopmentAnalysisRuleConfig> saveAll(List<DevelopmentAnalysisRuleConfig> configs);
    List<DevelopmentAnalysisRuleConfig> findByDevelopmentAnalysisId(UUID analysisId);
    void deleteByDevelopmentAnalysisId(UUID analysisId);
}
