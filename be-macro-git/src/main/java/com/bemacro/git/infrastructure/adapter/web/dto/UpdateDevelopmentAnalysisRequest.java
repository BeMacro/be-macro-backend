package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

/**
 * Request DTO for updating a Development Analysis.
 *
 * @author Omer Karabas
 */
@Builder
public record UpdateDevelopmentAnalysisRequest(
        String name,
        String description,
        String defaultBranch,
        AnalysisSettings settings,
        SchedulerConfig schedulerConfig) {
}
