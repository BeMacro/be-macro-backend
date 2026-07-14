package com.bemacro.git.presentation.request;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.presentation.dto.BottleneckRuleOverride;
import lombok.Builder;

import java.util.List;

/**
 * Request DTO for updating a Development Analysis.
 * All fields are optional - only provided fields will be updated.
 *
 * @author Omer Karabas
 */
@Builder
public record UpdateDevelopmentAnalysisRequest(
        String name,
        String description,
        AnalysisSettings settings,
        ExclusionConfig exclusionConfig,
        SchedulerConfig schedulerConfig,
        List<BottleneckRuleOverride> bottleneckOverrides) {
}
