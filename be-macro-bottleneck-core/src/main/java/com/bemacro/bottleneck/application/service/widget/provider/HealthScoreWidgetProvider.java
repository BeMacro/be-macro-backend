package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.dto.widget.HealthScoreResult;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Widget provider for bottleneck health score.
 * Health Score = (OK types / Total types) * 100
 */
@Component
public class HealthScoreWidgetProvider extends AbstractBottleneckWidgetProvider<ScorecardWidgetData> {

    /**
     * Threshold for considering health score change as "stable" (no significant change).
     * Changes below this percentage are considered stable.
     */
    private static final double STABILITY_THRESHOLD_PERCENT = 2.0;

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE;
    }

    @Override
    public ScorecardWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        int totalTypes = port.getTotalBottleneckTypes();

        // Current period
        List<BottleneckResultDto> currentResults = fetchResults(request);
        Set<String> currentTriggeredTypes = currentResults.stream()
            .map(BottleneckResultDto::getRuleCode)
            .collect(Collectors.toSet());
        HealthScoreResult currentHealth = bottleneckCalculator.calculateHealthScore(
            currentTriggeredTypes, totalTypes);

        // Previous period
        List<BottleneckResultDto> previousResults = fetchPreviousResults(request);
        Set<String> previousTriggeredTypes = previousResults.stream()
            .map(BottleneckResultDto::getRuleCode)
            .collect(Collectors.toSet());
        HealthScoreResult previousHealth = bottleneckCalculator.calculateHealthScore(
            previousTriggeredTypes, totalTypes);

        // Calculate change
        double changePercentage = currentHealth.getHealthScore() - previousHealth.getHealthScore();

        // For health score: higher is better, so positive change = INCREASED (good)
        TrendDirection direction;
        if (Math.abs(changePercentage) < STABILITY_THRESHOLD_PERCENT) {
            direction = TrendDirection.STABLE;
        } else {
            direction = changePercentage > 0 ? TrendDirection.INCREASED : TrendDirection.DECREASED;
        }

        return ScorecardWidgetData.builder()
            .value(ComparisonValue.builder()
                .current(Math.round(currentHealth.getHealthScore() * 10) / 10.0) // 1 decimal
                .previous(Math.round(previousHealth.getHealthScore() * 10) / 10.0)
                .changePercentage(Math.round(changePercentage * 10) / 10.0)
                .direction(direction)
                .build())
            .suffix("%")
            .description(String.format("%d/%d types OK",
                currentHealth.getOkTypesCount(), currentHealth.getTotalTypesCount()))
            .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE.getDescription())
            .visualizationType(VisualizationType.SCORECARD.getCode())
            .build();
    }
}
