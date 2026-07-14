package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.AnalysisType;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class TeamMetricSource {

    private UUID id;

    private TeamMetricProvider provider;

    private UUID analysisId;

    private AnalysisType analysisType;

    private Boolean enabled = true;
}
