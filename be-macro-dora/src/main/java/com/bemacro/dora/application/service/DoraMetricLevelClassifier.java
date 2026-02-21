package com.bemacro.dora.application.service;

import com.bemacro.dora.model.enums.DoraMetricLevel;
import org.springframework.stereotype.Component;

/**
 * Classifies DORA metric values into Elite/High/Medium/Low levels
 * based on DORA 2024 thresholds.
 */
@Component
public class DoraMetricLevelClassifier {

    /**
     * Classify Deployment Frequency level.
     * Elite: > 1/day (multi-deploy per day)
     * High: 1/day to 1/week
     * Medium: 1/week to 1/month
     * Low: < 1/month
     */
    public DoraMetricLevel classifyDeploymentFrequency(double deploymentsPerDay) {
        if (deploymentsPerDay >= 1.0) {
            return DoraMetricLevel.ELITE;
        } else if (deploymentsPerDay >= 1.0 / 7) {
            return DoraMetricLevel.HIGH;
        } else if (deploymentsPerDay >= 1.0 / 30) {
            return DoraMetricLevel.MEDIUM;
        } else {
            return DoraMetricLevel.LOW;
        }
    }

    /**
     * Classify Lead Time for Changes level.
     * Elite: < 1 hour (60 min)
     * High: < 1 week (10080 min)
     * Medium: < 1 month (43200 min)
     * Low: >= 1 month
     */
    public DoraMetricLevel classifyLeadTime(double medianMinutes) {
        if (medianMinutes < 60) {
            return DoraMetricLevel.ELITE;
        } else if (medianMinutes < 10080) {
            return DoraMetricLevel.HIGH;
        } else if (medianMinutes < 43200) {
            return DoraMetricLevel.MEDIUM;
        } else {
            return DoraMetricLevel.LOW;
        }
    }

    /**
     * Classify Change Failure Rate level.
     * Elite: 0-15%
     * High: 0-15%
     * Medium: 16-30%
     * Low: > 30%
     */
    public DoraMetricLevel classifyChangeFailureRate(double failureRatePercent) {
        if (failureRatePercent <= 15.0) {
            return DoraMetricLevel.HIGH; // Elite and High share same threshold
        } else if (failureRatePercent <= 30.0) {
            return DoraMetricLevel.MEDIUM;
        } else {
            return DoraMetricLevel.LOW;
        }
    }

    /**
     * Classify Failed Deployment Recovery Time level.
     * Elite: < 1 hour (60 min)
     * High: < 1 day (1440 min)
     * Medium: < 1 week (10080 min)
     * Low: >= 1 week
     */
    public DoraMetricLevel classifyRecoveryTime(double medianMinutes) {
        if (medianMinutes < 60) {
            return DoraMetricLevel.ELITE;
        } else if (medianMinutes < 1440) {
            return DoraMetricLevel.HIGH;
        } else if (medianMinutes < 10080) {
            return DoraMetricLevel.MEDIUM;
        } else {
            return DoraMetricLevel.LOW;
        }
    }

    /**
     * Calculate overall DORA level based on the lowest individual metric level.
     * The overall level is the minimum (weakest link) of all four metrics.
     */
    public DoraMetricLevel classifyOverall(DoraMetricLevel df, DoraMetricLevel lt, DoraMetricLevel cfr, DoraMetricLevel fdrt) {
        DoraMetricLevel min = df;
        if (lt != null && lt.getRank() < min.getRank()) min = lt;
        if (cfr != null && cfr.getRank() < min.getRank()) min = cfr;
        if (fdrt != null && fdrt.getRank() < min.getRank()) min = fdrt;
        return min;
    }
}
