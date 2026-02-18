package com.bemacro.git.infrastructure.adapter.web.mapper;

import com.bemacro.git.application.port.input.command.BottleneckOverrideCommand;
import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.git.application.port.input.command.UpdateAnalysisCommand;
import com.bemacro.git.infrastructure.adapter.web.dto.BottleneckRuleOverride;
import com.bemacro.git.infrastructure.adapter.web.dto.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateDevelopmentAnalysisRequest;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Maps Web DTOs to Application Commands.
 */
@Component
public class AnalysisCommandMapper {

    public CreateAnalysisCommand toCommand(CreateDevelopmentAnalysisRequest request) {
        if (request == null) {
            return null;
        }
        return CreateAnalysisCommand.builder()
                .datasourceId(request.datasourceId())
                .name(request.name())
                .description(request.description())
                .platform(request.platform())
                .selectionMode(request.selectionMode())
                .filterMode(request.filterMode())
                .analysisMode(request.analysisMode())
                .separateBy(request.separateBy())
                .organization(request.organization())
                .repositoryFullName(request.repositoryFullName())
                .repositoryUrl(request.repositoryUrl())
                .defaultBranch(request.defaultBranch())
                .settings(request.settings())
                .exclusionConfig(request.exclusionConfig())
                .schedulerConfig(request.schedulerConfig())
                .bottleneckOverrides(toCommandList(request.bottleneckOverrides()))
                .workScheduleOverride(request.workScheduleOverride())
                .createdBy(request.createdBy())
                .build();
    }

    public UpdateAnalysisCommand toCommand(UpdateDevelopmentAnalysisRequest request) {
        if (request == null) {
            return null;
        }
        return UpdateAnalysisCommand.builder()
                .name(request.name())
                .description(request.description())
                .defaultBranch(request.defaultBranch())
                .settings(request.settings())
                .exclusionConfig(request.exclusionConfig())
                .schedulerConfig(request.schedulerConfig())
                .bottleneckOverrides(toCommandList(request.bottleneckOverrides()))
                .build();
    }

    private List<BottleneckOverrideCommand> toCommandList(List<BottleneckRuleOverride> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        return dtos.stream()
                .map(this::toCommand)
                .collect(Collectors.toList());
    }

    private BottleneckOverrideCommand toCommand(BottleneckRuleOverride dto) {
        if (dto == null) {
            return null;
        }
        return BottleneckOverrideCommand.builder()
                .ruleCode(dto.ruleCode())
                .enabled(dto.enabled())
                .threshold(dto.threshold())
                .warningThreshold(dto.warningThreshold())
                .criticalThreshold(dto.criticalThreshold())
                .build();
    }
}
