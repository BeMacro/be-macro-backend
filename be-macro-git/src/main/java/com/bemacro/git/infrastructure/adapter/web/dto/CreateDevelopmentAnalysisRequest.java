package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

import java.util.UUID;

/**
 * Request DTO for creating a new Development Analysis.
 * 
 * Selection Modes:
 * - ALL_ACCESSIBLE: Analyze all repositories accessible with the token
 * - FILTER_BY_ORG: Analyze all repositories in a specific organization
 * - SINGLE_REPO: Analyze a single repository
 * 
 * Analysis Modes (for multi-repo selections):
 * - COMBINED: All repos in single analysis card (aggregated metrics)
 * - SEPARATE: Each repo/org gets its own analysis card
 * 
 * Separate By (when analysisMode = SEPARATE):
 * - ORGANIZATIONS: One analysis per organization
 * - REPOSITORIES: One analysis per repository
 * 
 * Wizard Steps:
 * 1. SOURCE: datasourceId, name, platform, selectionMode, analysisMode,
 * separateBy, organization, repositoryFullName, repositoryUrl
 * 2. METRICS: settings (churnThresholdDays, multipliers, PR thresholds)
 * 3. EXCLUSIONS: exclusionConfig (extensions, paths, size limits, bot filters)
 * 4. SCHEDULE: schedulerConfig (intervals, timeframe, activity threshold)
 * 5. PR_SETTINGS: included in settings (PR sizes, review targets, filters)
 * 6. REVIEW: confirmation (no additional fields)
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
        String selectionMode, // all_accessible, filter_by (from frontend)
        String filterMode, // url, org_all, org_repo (from frontend, used with filter_by)
        String analysisMode, // combined, separate (only for multi-repo selections)
        String separateBy, // organizations, repositories (only when analysisMode = separate)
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
        java.util.List<BottleneckRuleOverride> bottleneckOverrides,

        // Step 6: WORK SCHEDULE
        com.bemacro.settings.domain.entity.WorkScheduleConfig workScheduleOverride,

        // Audit
        String createdBy) {

    /**
     * Determines if this request will create multiple analyses.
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
