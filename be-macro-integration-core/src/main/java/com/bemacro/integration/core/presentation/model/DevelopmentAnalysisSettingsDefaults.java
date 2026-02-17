package com.bemacro.integration.core.presentation.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Global defaults for Development Analysis Settings.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysisSettingsDefaults {

    // Thresholds
    @Builder.Default
    private int legacyThresholdDays = 21;

    @Builder.Default
    private int largePrLines = 400;

    @Builder.Default
    private int reviewTimeTargetHours = 24;

    @Builder.Default
    private int initialSyncDays = 730;

    // Impact/Effort Multipliers
    @Builder.Default
    private double churnMultiplier = 0.7;

    @Builder.Default
    private double newWorkMultiplier = 1.0;

    @Builder.Default
    private double refactorMultiplier = 0.8;

    // Line Weight Multipliers
    @Builder.Default
    private double additionMultiplier = 1.0;

    @Builder.Default
    private double deletionMultiplier = 0.5;
}
