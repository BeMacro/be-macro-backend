package com.bemacro.git.infrastructure.adapter.persistence.entity;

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
public class EfficiencySettingsJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "churn_threshold_days")
    private Integer churnThresholdDays;

    @Column(name = "new_work_multiplier")
    private Double newWorkMultiplier;

    @Column(name = "refactor_multiplier")
    private Double refactorMultiplier;

    @Column(name = "churn_multiplier")
    private Double churnMultiplier;

    @Column(name = "help_others_multiplier")
    private Double helpOthersMultiplier;

    @Column(name = "addition_multiplier")
    private Double additionMultiplier;

    @Column(name = "deletion_multiplier")
    private Double deletionMultiplier;
}
