package com.bemacro.git.application.port.input.command;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

import java.util.List;

/**
 * Command for updating a Development Analysis.
 */
@Builder
public record UpdateAnalysisCommand(
        String name,
        String description,
        String defaultBranch,
        AnalysisSettings settings,
        ExclusionConfig exclusionConfig,
        SchedulerConfig schedulerConfig,
        List<BottleneckOverrideCommand> bottleneckOverrides) {
}
