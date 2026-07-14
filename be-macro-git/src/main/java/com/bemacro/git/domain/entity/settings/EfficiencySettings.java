package com.bemacro.git.domain.entity.settings;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EfficiencySettings {

    private UUID id;

    private Integer churnThresholdDays;

    private Double newWorkMultiplier;

    private Double refactorMultiplier;

    private Double churnMultiplier;

    private Double helpOthersMultiplier;

    private Double additionMultiplier;

    private Double deletionMultiplier;
}
