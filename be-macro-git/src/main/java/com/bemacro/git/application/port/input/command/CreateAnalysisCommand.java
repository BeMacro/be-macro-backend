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
 */
@Builder
public record CreateAnalysisCommand(
        // Step 1: SOURCE
        UUID datasourceId,
        String name,
        String description,
        String platform,
        String selectionMode,
        String filterMode,
        String analysisMode,
        String separateBy,
        String organization,
        String repositoryFullName,
        String repositoryUrl,
        String defaultBranch,

        // Step 2 & 5: METRICS & PR_SETTINGS
        AnalysisSettings settings,

        // Step 3: EXCLUSIONS
        ExclusionConfig exclusionConfig,

        // Step 4: SCHEDULE
        SchedulerConfig schedulerConfig,

        // Step 5: BOTTLENECKS
        List<BottleneckOverrideCommand> bottleneckOverrides,

        // Step 6: WORK SCHEDULE
        WorkScheduleConfig workScheduleOverride,

        // Audit
        String createdBy) {

    /**
     * Determines if this command will create multiple analyses.
     *
     * @return true if SEPARATE mode is selected
     */
    public boolean isSeparateMode() {
        return "separate".equalsIgnoreCase(analysisMode) || "SEPARATE".equals(analysisMode);
    }

    /**
     * Determines if separation should be by organizations or repositories.
     * Defaults to REPOSITORIES if not specified.
     *
     * @return true if separating by organizations
     */
    public boolean isSeparateByOrganizations() {
        return "organizations".equalsIgnoreCase(separateBy) || "ORGANIZATIONS".equals(separateBy);
    }
}
