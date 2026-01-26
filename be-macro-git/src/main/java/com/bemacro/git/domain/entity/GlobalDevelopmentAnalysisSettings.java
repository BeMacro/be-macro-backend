package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.entity.settings.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Global defaults for Development Analysis Settings.
 * Aggregates separate settings entities.
 */
@Entity
@Table(name = "global_development_analysis_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalDevelopmentAnalysisSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "efficiency_settings_id")
    private EfficiencySettings efficiencySettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "pr_settings_id")
    private PrSettings prSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "exclusion_settings_id")
    private ExclusionSettings exclusionSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "scheduler_settings_id")
    private SchedulerSettings schedulerSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "work_schedule_settings_id")
    private WorkScheduleSettings workScheduleSettings;

    // ============ ANALYSIS LIMITS ============

    @Column(name = "max_commits_per_run", nullable = false)
    @Builder.Default
    private int maxCommitsPerRun = 5000;

    @Column(name = "batch_size", nullable = false)
    @Builder.Default
    private int batchSize = 100;

    // ============ OVERRIDE PERMISSIONS ============

    @Column(name = "churn_threshold_override_allowed", nullable = false)
    @Builder.Default
    private boolean churnThresholdOverrideAllowed = true;

    @Column(name = "work_type_multipliers_override_allowed", nullable = false)
    @Builder.Default
    private boolean workTypeMultipliersOverrideAllowed = true;

    @Column(name = "file_operations_override_allowed", nullable = false)
    @Builder.Default
    private boolean fileOperationsOverrideAllowed = true;

    @Column(name = "file_exclusions_override_allowed", nullable = false)
    @Builder.Default
    private boolean fileExclusionsOverrideAllowed = true;

    @Column(name = "commit_exclusions_override_allowed", nullable = false)
    @Builder.Default
    private boolean commitExclusionsOverrideAllowed = true;

    @Column(name = "pr_size_override_allowed", nullable = false)
    @Builder.Default
    private boolean prSizeOverrideAllowed = true;

    @Column(name = "pr_time_targets_override_allowed", nullable = false)
    @Builder.Default
    private boolean prTimeTargetsOverrideAllowed = true;

    @Column(name = "pr_filters_override_allowed", nullable = false)
    @Builder.Default
    private boolean prFiltersOverrideAllowed = true;

    @Column(name = "scheduler_override_allowed", nullable = false)
    @Builder.Default
    private boolean schedulerOverrideAllowed = true;

    @Column(name = "bottleneck_rules_override_allowed", nullable = false)
    @Builder.Default
    private boolean bottleneckRulesOverrideAllowed = true;

    @Column(name = "work_schedule_override_allowed", nullable = false)
    @Builder.Default
    private boolean workScheduleOverrideAllowed = true;

    // ============ METADATA ============

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "updated_by")
    private String updatedBy;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public static GlobalDevelopmentAnalysisSettings createDefault() {
        return GlobalDevelopmentAnalysisSettings.builder()
                .efficiencySettings(new EfficiencySettings()) // Populate defaults if needed
                .prSettings(new PrSettings())
                .exclusionSettings(new ExclusionSettings())
                .schedulerSettings(new SchedulerSettings())
                .workScheduleSettings(new WorkScheduleSettings())
                .build();
    }

    /**
     * Converts to ExclusionConfig for default usage.
     */
    public ExclusionConfig toExclusionConfig() {
        if (exclusionSettings == null) {
            return ExclusionConfig.empty();
        }
        return ExclusionConfig.builder()
                .excludedExtensions(exclusionSettings.getExcludedExtensions())
                .excludedPaths(exclusionSettings.getExcludedPaths())
                .maxFileSizeKb(exclusionSettings.getMaxFileSizeKb())
                .maxLinesPerFile(exclusionSettings.getMaxLinesPerFile())
                .excludeMergeCommits(exclusionSettings.getExcludeMergeCommits())
                .excludeBotCommits(exclusionSettings.getExcludeBotCommits())
                .botPatterns(exclusionSettings.getBotPatterns())
                .build();
    }
}
