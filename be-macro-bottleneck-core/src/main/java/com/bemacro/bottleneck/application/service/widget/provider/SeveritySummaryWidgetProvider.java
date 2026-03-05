package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ValidationException;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData.BottleneckEntry;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData.Comparison;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData.PeriodData;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData.TrendPoint;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.application.service.widget.util.BottleneckAggregator;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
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

    /**
     * Threshold for considering count change as "stable" (no significant change).
     * Changes below this percentage are considered stable.
     */
    private static final double STABILITY_THRESHOLD_PERCENT = 5.0;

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
        Assert.notNull(severity, ErrorCode.VALIDATION_ERROR, "error.severityRequired");
        String value = severity.toString().toUpperCase();
        Assert.isTrue(List.of("CRITICAL", "WARNING", "INFO").contains(value),
                ErrorCode.VALIDATION_ERROR, "error.invalidSeverity");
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
        if (Math.abs(changePercent) < STABILITY_THRESHOLD_PERCENT) {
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
        // Use detectedAt as fallback if dateRangeStart is null
        Map<LocalDate, List<BottleneckResultDto>> byPeriod = results.stream()
            .collect(Collectors.groupingBy(r -> {
                java.time.Instant effectiveDate = r.getDateRangeStart() != null
                    ? r.getDateRangeStart()
                    : r.getDetectedAt();
                return effectiveDate != null
                    ? effectiveDate.atZone(ZoneId.systemDefault()).toLocalDate()
                    : LocalDate.now();
            }));

        // Build CUMULATIVE trend points sorted by date
        // Each point shows all unique bottleneck types seen UP TO AND INCLUDING that date
        List<LocalDate> sortedDates = byPeriod.keySet().stream()
            .sorted()
            .collect(Collectors.toList());

        Set<String> cumulativeTypes = new LinkedHashSet<>();
        Map<String, BottleneckEntry> cumulativeEntries = new LinkedHashMap<>();

        List<TrendPoint> trendPoints = new ArrayList<>();

        for (LocalDate date : sortedDates) {
            List<BottleneckResultDto> periodResults = byPeriod.get(date);

            // Add this period's entries to cumulative
            for (BottleneckResultDto r : periodResults) {
                String key = r.getRuleCode();
                if (!cumulativeTypes.contains(key)) {
                    cumulativeTypes.add(key);
                    cumulativeEntries.put(key, BottleneckEntry.builder()
                        .typeCode(key)
                        .title(typeTitles.getOrDefault(key, key))
                        .affectedCount(r.getAffectedCount())
                        .build());
                } else {
                    // Update affected count
                    BottleneckEntry existing = cumulativeEntries.get(key);
                    cumulativeEntries.put(key, BottleneckEntry.builder()
                        .typeCode(existing.getTypeCode())
                        .title(existing.getTitle())
                        .affectedCount(existing.getAffectedCount() + r.getAffectedCount())
                        .build());
                }
            }

            // Build trend point with cumulative data
            List<BottleneckEntry> entries = new ArrayList<>(cumulativeEntries.values());
            entries.sort((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));

            trendPoints.add(TrendPoint.builder()
                .date(date.toString())
                .count(cumulativeTypes.size())
                .bottlenecks(entries)
                .build());
        }

        return trendPoints;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY.getDescription())
            .visualizationType(VisualizationType.SCORECARD_GROUP.getCode())
            .supportedFilters(List.of("severity"))
            .build();
    }
}
