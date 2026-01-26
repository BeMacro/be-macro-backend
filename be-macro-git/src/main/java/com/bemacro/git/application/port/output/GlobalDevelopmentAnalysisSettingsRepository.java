package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;

import java.util.Optional;

public interface GlobalDevelopmentAnalysisSettingsRepository {
    GlobalDevelopmentAnalysisSettings save(GlobalDevelopmentAnalysisSettings settings);
    Optional<GlobalDevelopmentAnalysisSettings> find();
    GlobalDevelopmentAnalysisSettings getOrCreateDefault();
}
