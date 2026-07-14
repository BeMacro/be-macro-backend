package com.bemacro.git.infrastructure.adapter.team;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.organization.application.dto.DevelopmentAnalysisSummary;
import com.bemacro.organization.application.port.output.TeamDevelopmentDataPort;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitTeamDevelopmentDataAdapter implements TeamDevelopmentDataPort {

    private final WidgetRegistry widgetRegistry;
    private final DevelopmentAnalysisRepository analysisRepository;

    @Override
    public WidgetData getWidgetData(UUID analysisId, String widgetType, WidgetRequest request) {
        request.setAnalysisId(analysisId);
        return widgetRegistry.getData(request);
    }

    @Override
    public WidgetData getDetailData(UUID analysisId, String widgetType, WidgetRequest request) {
        request.setAnalysisId(analysisId);
        if (request.getSubContext() == null) {
            request.setSubContext("ALL");
        }
        return widgetRegistry.getData(request);
    }

    @Override
    public DevelopmentAnalysisSummary getAnalysisSummary(UUID analysisId) {
        return analysisRepository.findById(analysisId)
                .map(this::toSummary)
                .orElse(null);
    }

    private DevelopmentAnalysisSummary toSummary(DevelopmentAnalysis analysis) {
        return DevelopmentAnalysisSummary.builder()
                .analysisId(analysis.getId())
                .name(analysis.getName())
                .repositoryFullName(analysis.getRepositoryFullName())
                .platform(analysis.getDatasourceId() != null ? analysis.getDatasourceId().toString() : null)
                .build();
    }
}
