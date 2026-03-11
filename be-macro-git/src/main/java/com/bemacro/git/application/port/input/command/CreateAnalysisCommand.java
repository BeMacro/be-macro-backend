package com.bemacro.git.application.port.input.command;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

/**
 * Command for creating a new Development Analysis.
 * Each analysis represents a single repository (atomic).
 */
@Builder
public record CreateAnalysisCommand(
        UUID datasourceId,
        String name,
        String description,
        String platform,
        String organization,
        String repositoryFullName,
        String repositoryUrl,

        // METRICS & PR_SETTINGS
        AnalysisSettings settings,

        // EXCLUSIONS
        ExclusionConfig exclusionConfig,

        // SCHEDULE
        SchedulerConfig schedulerConfig,

        // BOTTLENECKS
        List<BottleneckOverrideCommand> bottleneckOverrides,

        // WORK SCHEDULE
        WorkScheduleConfig workScheduleOverride,

        // Audit
        String createdBy) {
}
