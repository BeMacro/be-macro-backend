package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class HealthScoreWidgetProvider extends BaseWidgetProvider<ScorecardWidgetData, BottleneckWidgetRequest> {

    private final StatisticsCalculator stats;
    private final List<BottleneckWidgetDataPort> dataPorts;

    public HealthScoreWidgetProvider(StatisticsCalculator stats, List<BottleneckWidgetDataPort> dataPorts) {
        super(stats);
        this.stats = stats;
        this.dataPorts = dataPorts;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public ScorecardWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        BottleneckWidgetDataPort dataPort = resolveDataPort(request.getContextType());

        List<BottleneckResultDto> currentResults = dataPort.getResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        List<BottleneckResultDto> previousResults = dataPort.getPreviousPeriodResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        int totalTypes = dataPort.getTotalBottleneckTypes();

        long currentTriggered = currentResults.stream()
                .map(BottleneckResultDto::getRuleCode)
                .distinct()
                .count();
        long previousTriggered = previousResults.stream()
                .map(BottleneckResultDto::getRuleCode)
                .distinct()
                .count();

        double currentScore = totalTypes == 0 ? 100.0
                : ((double) (totalTypes - currentTriggered) / totalTypes) * 100.0;
        double previousScore = totalTypes == 0 ? 100.0
                : ((double) (totalTypes - previousTriggered) / totalTypes) * 100.0;

        return ScorecardWidgetData.builder()
                .value(ComparisonValue.builder()
                        .current(Math.round(currentScore * 10.0) / 10.0)
                        .previous(Math.round(previousScore * 10.0) / 10.0)
                        .build())
                .suffix("%")
                .description(String.format("%d of %d bottleneck types are healthy", totalTypes - currentTriggered, totalTypes))
                .build();
    }

    private BottleneckWidgetDataPort resolveDataPort(String contextType) {
        return dataPorts.stream()
                .filter(port -> port.getContextType().equals(contextType))
                .findFirst()
                .orElse(dataPorts.get(0));
    }
}
