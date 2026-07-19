package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SeveritySummaryWidgetProvider extends BaseWidgetProvider<SeveritySummaryWidgetData, BottleneckWidgetRequest> {

    private final StatisticsCalculator stats;
    private final List<BottleneckWidgetDataPort> dataPorts;

    public SeveritySummaryWidgetProvider(StatisticsCalculator stats, List<BottleneckWidgetDataPort> dataPorts) {
        super(stats);
        this.stats = stats;
        this.dataPorts = dataPorts;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public SeveritySummaryWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        String severity = getRequiredFilter(request, "severity");
        BottleneckWidgetDataPort dataPort = resolveDataPort(request.getContextType());

        Map<String, BottleneckTypeDefinitionDto> defMap = dataPort.getTypeDefinitions().stream()
                .collect(Collectors.toMap(BottleneckTypeDefinitionDto::getTypeCode, Function.identity(), (a, b) -> a));

        List<BottleneckResultDto> currentResults = dataPort.getResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        List<BottleneckResultDto> previousResults = dataPort.getPreviousPeriodResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        SeveritySummaryWidgetData.PeriodData currentPeriod = buildPeriodData(currentResults, severity, defMap);
        SeveritySummaryWidgetData.PeriodData previousPeriod = buildPeriodData(previousResults, severity, defMap);

        int currentCount = currentPeriod.getCount();
        int previousCount = previousPeriod.getCount();
        double changePercent = previousCount == 0
                ? (currentCount > 0 ? 100.0 : 0.0)
                : ((double) (currentCount - previousCount) / previousCount) * 100.0;

        TrendDirection direction;
        if (currentCount > previousCount) {
            direction = TrendDirection.INCREASED;
        } else if (currentCount < previousCount) {
            direction = TrendDirection.DECREASED;
        } else {
            direction = TrendDirection.STABLE;
        }

        return SeveritySummaryWidgetData.builder()
                .severity(severity)
                .current(currentPeriod)
                .previous(previousPeriod)
                .comparison(SeveritySummaryWidgetData.Comparison.builder()
                        .changePercent(changePercent)
                        .direction(direction)
                        .build())
                .trend(List.of())
                .build();
    }

    private SeveritySummaryWidgetData.PeriodData buildPeriodData(
            List<BottleneckResultDto> results, String severity,
            Map<String, BottleneckTypeDefinitionDto> defMap) {
        List<BottleneckResultDto> filtered = results.stream()
                .filter(r -> severity.equals(r.getSeverity()))
                .toList();

        Map<String, List<BottleneckResultDto>> grouped = filtered.stream()
                .collect(Collectors.groupingBy(BottleneckResultDto::getRuleCode));

        List<SeveritySummaryWidgetData.BottleneckEntry> entries = grouped.entrySet().stream()
                .map(entry -> {
                    String ruleCode = entry.getKey();
                    BottleneckTypeDefinitionDto def = defMap.get(ruleCode);
                    int affectedCount = entry.getValue().stream()
                            .mapToInt(BottleneckResultDto::getAffectedCount).sum();
                    return SeveritySummaryWidgetData.BottleneckEntry.builder()
                            .typeCode(ruleCode)
                            .title(def != null ? def.getTitle() : ruleCode)
                            .affectedCount(affectedCount)
                            .build();
                })
                .toList();

        return SeveritySummaryWidgetData.PeriodData.builder()
                .count(grouped.size())
                .bottlenecks(entries)
                .build();
    }

    private BottleneckWidgetDataPort resolveDataPort(String contextType) {
        return dataPorts.stream()
                .filter(port -> port.getContextType().equals(contextType))
                .findFirst()
                .orElse(dataPorts.getFirst());
    }
}
