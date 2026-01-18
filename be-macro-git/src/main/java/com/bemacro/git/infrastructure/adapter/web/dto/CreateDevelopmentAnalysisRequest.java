package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

import java.util.UUID;

/**
 * Request DTO for creating a new Development Analysis.
 *
 * @author Omer Karabas
 */
@Builder
public record CreateDevelopmentAnalysisRequest(
        UUID datasourceId,
        String name,
        String description,
        String platform,
        String organization,
        String repositoryFullName,
        String repositoryUrl,
        String defaultBranch,
        AnalysisSettings settings,
        SchedulerConfig schedulerConfig,
        String createdBy) {
}
