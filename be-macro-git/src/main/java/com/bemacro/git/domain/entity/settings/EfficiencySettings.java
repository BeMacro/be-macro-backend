package com.bemacro.git.domain.entity.settings;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "efficiency_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EfficiencySettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Core Threshold
    @Column(name = "churn_threshold_days")
    private Integer churnThresholdDays;

    // Work Type Multipliers
    @Column(name = "new_work_multiplier")
    private Double newWorkMultiplier;

    @Column(name = "refactor_multiplier")
    private Double refactorMultiplier;

    @Column(name = "churn_multiplier")
    private Double churnMultiplier;

    @Column(name = "help_others_multiplier")
    private Double helpOthersMultiplier;

    // Line Impact Multipliers
    @Column(name = "addition_multiplier")
    private Double additionMultiplier;

    @Column(name = "deletion_multiplier")
    private Double deletionMultiplier;
}
