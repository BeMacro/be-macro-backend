package com.bemacro.dora.infrastructure.adapter.persistence.entity;

import com.bemacro.dora.model.enums.EnvironmentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dora_environment_configs",
       uniqueConstraints = @UniqueConstraint(columnNames = {"dora_analysis_id", "environment_name"}))
public class DoraEnvironmentConfigJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dora_analysis_id", nullable = false)
    private UUID doraAnalysisId;

    @Column(name = "environment_name", nullable = false)
    private String environmentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "environment_type", nullable = false)
    private EnvironmentType environmentType;

    @Column(name = "is_production", nullable = false)
    private Boolean isProduction;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @PrePersist
    protected void onCreate() {
        if (environmentType == null) environmentType = EnvironmentType.CUSTOM;
        if (isProduction == null) isProduction = false;
        if (enabled == null) enabled = true;
    }
}
