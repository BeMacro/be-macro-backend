package com.bemacro.organization.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.organization.domain.enums.AnalysisType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "team_metric_sources",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"provider_id", "analysis_id"}))
@Getter
@Setter
public class TeamMetricSource extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private TeamMetricProvider provider;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type", nullable = false)
    private AnalysisType analysisType;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;
}
