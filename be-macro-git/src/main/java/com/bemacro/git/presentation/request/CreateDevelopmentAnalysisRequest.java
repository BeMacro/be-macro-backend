package com.bemacro.git.presentation.request;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.presentation.dto.BottleneckRuleOverride;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating a new Development Analysis.
 * Each analysis represents a single repository (atomic).
 *
 * @author Omer Karabas
 */
@Builder
public record CreateDevelopmentAnalysisRequest(
        // Step 1: SOURCE
        UUID datasourceId,
        String name,
        String description,
        String platform,
        String organization,
        String repositoryFullName,
        String repositoryUrl,

        // Step 2 & 5: METRICS & PR_SETTINGS
        AnalysisSettings settings,

        // Step 3: EXCLUSIONS
        ExclusionConfig exclusionConfig,

        // Step 4: SCHEDULE
        SchedulerConfig schedulerConfig,

        // Step 5: BOTTLENECKS
        List<BottleneckRuleOverride> bottleneckOverrides,

        // Step 6: WORK SCHEDULE
        com.bemacro.settings.domain.entity.WorkScheduleConfig workScheduleOverride,

        // Audit
        String createdBy) {
}
