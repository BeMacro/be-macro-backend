package com.bemacro.git.domain.valueobject.metrics;

import lombok.Builder;

/**
 * Breakdown of PR cycle time into distinct phases.
 * 
 * Phases:
 * - CODING: First commit → PR created
 * - PICKUP: PR created → First review
 * - REVIEW: First review → Last approval
 * - MERGE: Last approval → Merged
 *
 * All times are in minutes for precision.
 *
 * @author Ömer Karabaş
 */
@Builder
public record CycleTimeBreakdown(
        Long codingMinutes,
        Long pickupMinutes,
        Long reviewMinutes,
        Long mergeMinutes
) {
    /**
     * Creates empty breakdown.
     */
    public static CycleTimeBreakdown empty() {
        return new CycleTimeBreakdown(null, null, null, null);
    }

    /**
     * Total cycle time in minutes.
     */
    public Long totalMinutes() {
        long total = 0;
        if (codingMinutes != null) total += codingMinutes;
        if (pickupMinutes != null) total += pickupMinutes;
        if (reviewMinutes != null) total += reviewMinutes;
        if (mergeMinutes != null) total += mergeMinutes;
        return total > 0 ? total : null;
    }

    /**
     * Total cycle time in hours.
     */
    public Double totalHours() {
        Long minutes = totalMinutes();
        return minutes != null ? minutes / 60.0 : null;
    }

    /**
     * Coding time in hours.
     */
    public Double codingHours() {
        return codingMinutes != null ? codingMinutes / 60.0 : null;
    }

    /**
     * Pickup time in hours.
     */
    public Double pickupHours() {
        return pickupMinutes != null ? pickupMinutes / 60.0 : null;
    }

    /**
     * Review time in hours.
     */
    public Double reviewHours() {
        return reviewMinutes != null ? reviewMinutes / 60.0 : null;
    }

    /**
     * Merge time in hours.
     */
    public Double mergeHours() {
        return mergeMinutes != null ? mergeMinutes / 60.0 : null;
    }

    /**
     * Checks if pickup time meets target.
     */
    public boolean pickupMeetsTarget(long targetHours) {
        return pickupMinutes != null && pickupMinutes <= targetHours * 60;
    }

    /**
     * Checks if review time meets target.
     */
    public boolean reviewMeetsTarget(long targetHours) {
        return reviewMinutes != null && reviewMinutes <= targetHours * 60;
    }

    /**
     * Checks if total cycle time meets target.
     */
    public boolean totalMeetsTarget(long targetHours) {
        Long total = totalMinutes();
        return total != null && total <= targetHours * 60;
    }
}
