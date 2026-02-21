package com.bemacro.dora.domain.entity;

import com.bemacro.dora.model.enums.EnvironmentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraEnvironmentConfig {
    private UUID id;
    private UUID doraAnalysisId;
    private String environmentName;
    private EnvironmentType environmentType;
    private Boolean isProduction;
    private Boolean enabled;
}
