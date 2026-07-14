package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "global_development_analysis_settings")
@NamedEntityGraph(
    name = "GlobalDevelopmentAnalysisSettings.withAllSettings",
    attributeNodes = {
        @NamedAttributeNode("efficiencySettings"),
        @NamedAttributeNode("prSettings"),
        @NamedAttributeNode("exclusionSettings"),
        @NamedAttributeNode("schedulerSettings"),
        @NamedAttributeNode("workScheduleSettings")
    }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalDevelopmentAnalysisSettingsJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "efficiency_settings_id")
    private EfficiencySettingsJpaEntity efficiencySettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "pr_settings_id")
    private PrSettingsJpaEntity prSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "exclusion_settings_id")
    private ExclusionSettingsJpaEntity exclusionSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "scheduler_settings_id")
    private SchedulerSettingsJpaEntity schedulerSettings;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "work_schedule_settings_id")
    private WorkScheduleSettingsJpaEntity workScheduleSettings;

    @Column(name = "max_commits_per_run", nullable = false)
    @Builder.Default
    private int maxCommitsPerRun = 5000;

    @Column(name = "batch_size", nullable = false)
    @Builder.Default
    private int batchSize = 100;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "updated_by")
    private String updatedBy;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
