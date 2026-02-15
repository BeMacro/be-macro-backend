package com.bemacro.bottleneck.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.widget.domain.BottleneckWidgetType;
import com.bemacro.bottleneck.widget.model.request.BottleneckWidgetRequest;
import com.bemacro.bottleneck.widget.model.response.SeveritySummaryWidgetData;
import com.bemacro.bottleneck.widget.model.response.SeveritySummaryWidgetData.BottleneckEntry;
import com.bemacro.bottleneck.widget.model.response.SeveritySummaryWidgetData.Comparison;
import com.bemacro.bottleneck.widget.model.response.SeveritySummaryWidgetData.PeriodData;
import com.bemacro.bottleneck.widget.model.response.SeveritySummaryWidgetData.TrendPoint;
import com.bemacro.bottleneck.widget.util.BottleneckAggregator;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Widget provider for bottleneck severity summary.
 * Returns data for a specific severity level (CRITICAL, WARNING, INFO).
 * Use severity filter in request to specify which severity to get.
 */
@Component
public class SeveritySummaryWidgetProvider extends AbstractBottleneckWidgetProvider<SeveritySummaryWidgetData> {

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY;
    }

    @Override
    public SeveritySummaryWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        String severity = getSeverityFilter(request);
        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        Map<String, String> typeTitles = getTypeTitles(port);

        // Current period - filter by severity
        List<BottleneckResultDto> currentResults = fetchResults(request).stream()
            .filter(r -> severity.equals(r.getSeverity()))
            .collect(Collectors.toList());
        PeriodData current = buildPeriodData(currentResults, typeTitles);

        // Previous period - filter by severity
        List<BottleneckResultDto> previousResults = fetchPreviousResults(request).stream()
            .filter(r -> severity.equals(r.getSeverity()))
            .collect(Collectors.toList());
        PeriodData previous = buildPeriodData(previousResults, typeTitles);

        // Comparison
        Comparison comparison = calculateComparison(current.getCount(), previous.getCount());

        // Trend data
        List<TrendPoint> trend = buildTrendData(request, severity, typeTitles);

        return SeveritySummaryWidgetData.builder()
            .severity(severity)
            .current(current)
            .previous(previous)
            .comparison(comparison)
            .trend(trend)
            .build();
    }

    private String getSeverityFilter(BottleneckWidgetRequest request) {
        Object severity = request.getFilters().get("severity");
        if (severity == null) {
            throw new IllegalArgumentException("severity filter is required (CRITICAL, WARNING, or INFO)");
        }
        String value = severity.toString().toUpperCase();
        if (!List.of("CRITICAL", "WARNING", "INFO").contains(value)) {
            throw new IllegalArgumentException("Invalid severity: " + value + ". Must be CRITICAL, WARNING, or INFO");
        }
        return value;
    }

    private Map<String, String> getTypeTitles(BottleneckWidgetDataPort port) {
        return port.getTypeDefinitions().stream()
            .collect(Collectors.toMap(
                BottleneckTypeDefinitionDto::getTypeCode,
                BottleneckTypeDefinitionDto::getTitle,
                (a, b) -> a
            ));
    }

    private PeriodData buildPeriodData(List<BottleneckResultDto> results, Map<String, String> typeTitles) {
        // Use utility for aggregation
        List<BottleneckAggregator.BottleneckEntry> aggregated = BottleneckAggregator.aggregateToEntries(
            results,
            ruleCode -> typeTitles.getOrDefault(ruleCode, ruleCode)
        );

        // Convert to widget-specific entry type
        List<BottleneckEntry> entries = aggregated.stream()
            .map(e -> BottleneckEntry.builder()
                .typeCode(e.getTypeCode())
                .title(e.getTitle())
                .affectedCount(e.getAffectedCount())
                .build())
            .collect(Collectors.toList());

        return PeriodData.builder()
            .count(entries.size())
            .bottlenecks(entries)
            .build();
    }

    private Comparison calculateComparison(int currentCount, int previousCount) {
        double changePercent = previousCount == 0 ? 0 :
            ((currentCount - previousCount) / (double) previousCount) * 100;

        TrendDirection direction;
        if (Math.abs(changePercent) < 5) {
            direction = TrendDirection.STABLE;
        } else if (changePercent < 0) {
            direction = TrendDirection.DECREASED; // Less = good
        } else {
            direction = TrendDirection.INCREASED; // More = bad
        }

        return Comparison.builder()
            .changePercent(Math.round(changePercent * 10) / 10.0)
            .direction(direction)
            .build();
    }

    private List<TrendPoint> buildTrendData(BottleneckWidgetRequest request, String severity, Map<String, String> typeTitles) {
        // Fetch all results and filter by severity
        List<BottleneckResultDto> results = fetchResults(request).stream()
            .filter(r -> severity.equals(r.getSeverity()))
            .collect(Collectors.toList());

        // Group by dateRangeStart (the period each detection covered)
        Map<LocalDate, List<BottleneckResultDto>> byPeriod = results.stream()
            .filter(r -> r.getDateRangeStart() != null)
            .collect(Collectors.groupingBy(r ->
                r.getDateRangeStart().atZone(ZoneId.systemDefault()).toLocalDate()
            ));

        // Build trend points sorted by date
        return byPeriod.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> {
                LocalDate date = entry.getKey();
                List<BottleneckResultDto> periodResults = entry.getValue();

                // Use utility for aggregation
                List<BottleneckAggregator.BottleneckEntry> aggregated = BottleneckAggregator.aggregateToEntries(
                    periodResults,
                    ruleCode -> typeTitles.getOrDefault(ruleCode, ruleCode)
                );

                // Convert to widget-specific entry type
                List<BottleneckEntry> entries = aggregated.stream()
                    .map(e -> BottleneckEntry.builder()
                        .typeCode(e.getTypeCode())
                        .title(e.getTitle())
                        .affectedCount(e.getAffectedCount())
                        .build())
                    .collect(Collectors.toList());

                return TrendPoint.builder()
                    .date(date.toString())
                    .count(entries.size())
                    .bottlenecks(entries)
                    .build();
            })
            .collect(Collectors.toList());
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getDescription())
            .visualizationType("SEVERITY_SUMMARY")
            .supportedFilters(List.of("severity"))
            .build();
    }
}
