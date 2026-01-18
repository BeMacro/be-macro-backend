package com.bemacro.integration.core.model;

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

    @Builder.Default
    private int legacyThresholdDays = 21;

    @Builder.Default
    private int largePrLines = 400;

    @Builder.Default
    private int reviewTimeTargetHours = 24;

    @Builder.Default
    private int initialSyncDays = 730;
}
