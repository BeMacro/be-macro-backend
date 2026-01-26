package com.bemacro.git.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Configuration overrides for bottleneck rules specific to a Development Analysis.
 * Stores only values that are overridden.
 */
@Entity
@Table(name = "development_analysis_rule_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysisRuleConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private DevelopmentAnalysis developmentAnalysis;

    @Column(name = "rule_code", nullable = false, length = 50)
    private String ruleCode;

    @Column
    private Boolean enabled;

    @Column
    private Double threshold;

    @Column(name = "warning_threshold")
    private Double warningThreshold;

    @Column(name = "critical_threshold")
    private Double criticalThreshold;
}
