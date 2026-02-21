package com.bemacro.dora.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * DORA performance level classification based on DORA 2024 thresholds.
 * <ul>
 *   <li>ELITE  - DF: multi/day, LT: &lt;1h, FDRT: &lt;1h, CFR: 0-15%</li>
 *   <li>HIGH   - DF: daily-weekly, LT: &lt;1week, FDRT: &lt;1day, CFR: 0-15%</li>
 *   <li>MEDIUM - DF: weekly-monthly, LT: &lt;1month, FDRT: &lt;1week, CFR: 16-30%</li>
 *   <li>LOW    - DF: &gt;monthly, LT: &gt;1month, FDRT: &gt;1week, CFR: &gt;30%</li>
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum DoraMetricLevel {

    ELITE("Elite", 4),
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1);

    private final String displayName;
    private final int rank;
}
