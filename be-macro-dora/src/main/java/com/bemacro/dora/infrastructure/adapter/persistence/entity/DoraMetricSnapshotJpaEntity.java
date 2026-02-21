package com.bemacro.dora.infrastructure.adapter.persistence.entity;

import com.bemacro.dora.model.enums.DoraMetricLevel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dora_metric_snapshots",
       uniqueConstraints = @UniqueConstraint(columnNames = {"dora_analysis_id", "period_start", "period_end"}))
public class DoraMetricSnapshotJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dora_analysis_id", nullable = false)
    private UUID doraAnalysisId;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    // Deployment Frequency
    @Column(name = "deployment_count")
    private Integer deploymentCount;

    @Column(name = "deployment_frequency_per_day")
    private Double deploymentFrequencyPerDay;

    @Enumerated(EnumType.STRING)
    @Column(name = "df_level")
    private DoraMetricLevel dfLevel;

    // Lead Time
    @Column(name = "lead_time_median_minutes")
    private Double leadTimeMedianMinutes;

    @Column(name = "lead_time_mean_minutes")
    private Double leadTimeMeanMinutes;

    @Column(name = "lead_time_p90_minutes")
    private Double leadTimeP90Minutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "lt_level")
    private DoraMetricLevel ltLevel;

    // Change Failure Rate
    @Column(name = "total_deployments_in_period")
    private Integer totalDeploymentsInPeriod;

    @Column(name = "failed_deployments_in_period")
    private Integer failedDeploymentsInPeriod;

    @Column(name = "change_failure_rate_percent")
    private Double changeFailureRatePercent;

    @Enumerated(EnumType.STRING)
    @Column(name = "cfr_level")
    private DoraMetricLevel cfrLevel;

    // Recovery Time
    @Column(name = "recovery_time_median_minutes")
    private Double recoveryTimeMedianMinutes;

    @Column(name = "recovery_time_mean_minutes")
    private Double recoveryTimeMeanMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "fdrt_level")
    private DoraMetricLevel fdrtLevel;

    // Overall
    @Enumerated(EnumType.STRING)
    @Column(name = "overall_level")
    private DoraMetricLevel overallLevel;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    @PrePersist
    protected void onCreate() {
        if (calculatedAt == null) calculatedAt = Instant.now();
    }
}
