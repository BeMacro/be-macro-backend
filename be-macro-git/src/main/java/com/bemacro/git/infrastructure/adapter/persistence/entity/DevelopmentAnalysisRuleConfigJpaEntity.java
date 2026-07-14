package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * JPA entity for DevelopmentAnalysisRuleConfig.
 * Maps to the 'development_analysis_rule_configs' table.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "development_analysis_rule_configs", indexes = {
        @Index(name = "idx_rule_config_analysis", columnList = "analysis_id"),
        @Index(name = "idx_rule_config_rule_code", columnList = "rule_code")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysisRuleConfigJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private DevelopmentAnalysisJpaEntity developmentAnalysis;

    @Column(name = "rule_code", nullable = false, length = 50)
    private String ruleCode;

    @Column(name = "enabled")
    private Boolean enabled;

    @Column(name = "threshold")
    private Double threshold;

    @Column(name = "warning_threshold")
    private Double warningThreshold;

    @Column(name = "critical_threshold")
    private Double criticalThreshold;
}