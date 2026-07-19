package com.bemacro.organization.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.organization.application.dto.DevelopmentAnalysisSummary;
import com.bemacro.organization.application.dto.TeamWidgetRequest;
import com.bemacro.organization.application.port.output.TeamBottleneckDataPort;
import com.bemacro.organization.application.port.output.TeamDevelopmentDataPort;
import com.bemacro.organization.application.port.output.TeamMetricProviderRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.enums.AggregationMethod;
import com.bemacro.organization.domain.enums.AnalysisType;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.presentation.dto.TeamMetricBreakdown;
import com.bemacro.organization.presentation.dto.TeamMetricsResponse;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamMetricsServiceImpl implements TeamMetricsService {

    private final TeamRepository teamRepository;
    private final TeamMetricProviderRepository providerRepository;
    private final TeamDevelopmentDataPort developmentDataPort;
    private final TeamBottleneckDataPort bottleneckDataPort;

    @Override
    public TeamMetricsResponse getTeamMetrics(UUID teamId, String widgetType,
                                               AggregationMethod aggregationMethod,
                                               LocalDate startDate, LocalDate endDate) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new TeamNotFoundException(teamId));

        DateRange dateRange = buildDateRange(startDate, endDate);
        List<Team> children = teamRepository.findByParentTeamId(teamId);

        if (CollectionUtils.isEmpty(children)) {
            return buildLeafMetrics(team, widgetType, aggregationMethod, dateRange);
        }

        return buildParentMetrics(team, children, widgetType, aggregationMethod, dateRange);
    }

    @Override
    public TeamMetricsResponse getTeamMetricsDetail(UUID teamId, String widgetType,
                                                     UUID childId, String subContext,
                                                     int page, int size) {
        Assert.notNull(childId, ErrorCode.BAD_REQUEST, "error.childIdRequired");

        WidgetRequest request = buildRequest(widgetType, null);
        request.setSubContext(subContext);
        request.setPage(PageCriteria.builder().page(page).size(size).build());

        WidgetData detailData = developmentDataPort.getDetailData(childId, widgetType, request);

        return new TeamMetricsResponse(
                detailData,
                List.of(),
                "DETAIL",
                null
        );
    }

    // ==================== Leaf Team (per-repo breakdown) ====================

    private TeamMetricsResponse buildLeafMetrics(Team team, String widgetType,
                                                  AggregationMethod aggregationMethod,
                                                  DateRange dateRange) {
        List<MetricSourceInfo> sources = getEnabledSources(team.getId());

        if (CollectionUtils.isEmpty(sources)) {
            return emptyResponse(aggregationMethod);
        }

        List<SourceResult> sourceResults = fetchWidgetDataForSources(sources, widgetType, dateRange);
        WidgetData aggregate = aggregateWidgetData(sourceResults, aggregationMethod);

        List<TeamMetricBreakdown> breakdown = sourceResults.stream()
                .map(result -> new TeamMetricBreakdown(
                        result.sourceInfo.analysisId().toString(),
                        result.sourceInfo.displayName(),
                        "REPOSITORY",
                        result.data
                ))
                .toList();

        return new TeamMetricsResponse(aggregate, breakdown, "REPOSITORY", aggregationMethod.name());
    }

    // ==================== Parent Team (per-child breakdown) ====================

    private TeamMetricsResponse buildParentMetrics(Team team, List<Team> children,
                                                    String widgetType,
                                                    AggregationMethod aggregationMethod,
                                                    DateRange dateRange) {
        List<TeamMetricBreakdown> breakdown = new ArrayList<>();
        List<SourceResult> allChildResults = new ArrayList<>();

        for (Team child : children) {
            TeamMetricsResponse childResponse = getTeamMetrics(
                    child.getId(), widgetType, aggregationMethod,
                    dateRange != null ? dateRange.getStartDate() : null,
                    dateRange != null ? dateRange.getEndDate() : null
            );

            breakdown.add(new TeamMetricBreakdown(
                    child.getId().toString(),
                    child.getName(),
                    "TEAM",
                    childResponse.aggregate()
            ));
        }

        // Aggregate from unique repos across all descendants (dedup)
        Set<UUID> uniqueAnalysisIds = collectUniqueAnalysisIds(team.getId());
        WidgetData aggregate;

        if (CollectionUtils.isEmpty(uniqueAnalysisIds)) {
            aggregate = null;
        } else {
            List<SourceResult> uniqueResults = fetchWidgetDataForAnalysisIds(
                    uniqueAnalysisIds, widgetType, dateRange);
            aggregate = aggregateWidgetData(uniqueResults, aggregationMethod);
        }

        return new TeamMetricsResponse(aggregate, breakdown, "TEAM", aggregationMethod.name());
    }

    // ==================== Data Fetching ====================

    private List<SourceResult> fetchWidgetDataForSources(List<MetricSourceInfo> sources,
                                                          String widgetType,
                                                          DateRange dateRange) {
        List<SourceResult> results = new ArrayList<>();
        for (MetricSourceInfo source : sources) {
            try {
                WidgetRequest request = buildRequest(widgetType, dateRange);
                WidgetData data = isBottleneckWidget(widgetType)
                        ? fetchBottleneckData(source.analysisId(), widgetType, request)
                        : developmentDataPort.getWidgetData(source.analysisId(), widgetType, request);
                results.add(new SourceResult(source, data));
            } catch (RuntimeException e) {
                log.warn("Failed to fetch widget data for analysis {}: {}", source.analysisId(), e.getMessage());
            }
        }
        return results;
    }

    private List<SourceResult> fetchWidgetDataForAnalysisIds(Set<UUID> analysisIds,
                                                              String widgetType,
                                                              DateRange dateRange) {
        List<SourceResult> results = new ArrayList<>();
        for (UUID analysisId : analysisIds) {
            try {
                DevelopmentAnalysisSummary summary = developmentDataPort.getAnalysisSummary(analysisId);
                if (summary == null) continue;

                MetricSourceInfo sourceInfo = new MetricSourceInfo(
                        analysisId, summary.getName(), summary.getRepositoryFullName());

                WidgetRequest request = buildRequest(widgetType, dateRange);
                WidgetData data = isBottleneckWidget(widgetType)
                        ? fetchBottleneckData(analysisId, widgetType, request)
                        : developmentDataPort.getWidgetData(analysisId, widgetType, request);
                results.add(new SourceResult(sourceInfo, data));
            } catch (RuntimeException e) {
                log.warn("Failed to fetch widget data for analysis {}: {}", analysisId, e.getMessage());
            }
        }
        return results;
    }

    private WidgetData fetchBottleneckData(UUID analysisId, String widgetType, WidgetRequest request) {
        if (widgetType.contains("HEALTH_SCORE")) {
            return bottleneckDataPort.getHealthScore(analysisId, request);
        } else if (widgetType.contains("SEVERITY_SUMMARY")) {
            String severity = (String) request.getFilters().get("severity");
            return bottleneckDataPort.getSeveritySummary(analysisId, severity, request);
        } else if (widgetType.contains("BOTTLENECK_LIST")) {
            return bottleneckDataPort.getBottleneckList(analysisId, request);
        }
        return bottleneckDataPort.getHealthScore(analysisId, request);
    }

    // ==================== Aggregation ====================

    private WidgetData aggregateWidgetData(List<SourceResult> results, AggregationMethod method) {
        if (CollectionUtils.isEmpty(results)) return null;
        if (results.size() == 1) return results.getFirst().data;

        List<WidgetData> dataList = results.stream()
                .map(r -> r.data)
                .filter(Objects::nonNull)
                .toList();

        if (CollectionUtils.isEmpty(dataList)) return null;

        WidgetData first = dataList.getFirst();
        if (first instanceof ScorecardWidgetData) {
            return aggregateScorecards(dataList, method);
        }

        // For non-scorecard types, return first result as representative aggregate
        return first;
    }

    private ScorecardWidgetData aggregateScorecards(List<WidgetData> dataList, AggregationMethod method) {
        List<ScorecardWidgetData> scorecards = dataList.stream()
                .filter(ScorecardWidgetData.class::isInstance)
                .map(ScorecardWidgetData.class::cast)
                .filter(s -> s.getValue() != null && s.getValue().getCurrent() != null)
                .toList();

        if (CollectionUtils.isEmpty(scorecards)) return null;

        List<Double> values = scorecards.stream()
                .map(s -> toDouble(s.getValue().getCurrent()))
                .filter(Objects::nonNull)
                .toList();

        if (CollectionUtils.isEmpty(values)) return null;

        double aggregatedValue = switch (method) {
            case SUM -> values.stream().mapToDouble(Double::doubleValue).sum();
            case AVERAGE -> values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            case MEDIAN -> calculateMedian(values);
            case WEIGHTED_AVERAGE -> values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        };

        ScorecardWidgetData firstScorecard = scorecards.getFirst();
        return ScorecardWidgetData.builder()
                .value(ComparisonValue.builder()
                        .current(aggregatedValue)
                        .build())
                .suffix(firstScorecard.getSuffix())
                .description(firstScorecard.getDescription())
                .build();
    }

    private double calculateMedian(List<Double> values) {
        List<Double> sorted = values.stream().sorted().toList();
        int size = sorted.size();
        if (size % 2 == 0) {
            return (sorted.get(size / 2 - 1) + sorted.get(size / 2)) / 2.0;
        }
        return sorted.get(size / 2);
    }

    private Double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String str) {
            try {
                return Double.parseDouble(str);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    // ==================== Source Collection ====================

    private List<MetricSourceInfo> getEnabledSources(UUID teamId) {
        List<TeamMetricProvider> providers = providerRepository.findByTeamIdAndEnabledTrue(teamId);
        List<MetricSourceInfo> sources = new ArrayList<>();

        for (TeamMetricProvider provider : providers) {
            List<TeamMetricSource> providerSources = providerRepository.findSourcesByProviderId(provider.getId());
            for (TeamMetricSource source : providerSources) {
                if (Boolean.TRUE.equals(source.getEnabled()) && source.getAnalysisType() == AnalysisType.DEVELOPMENT) {
                    DevelopmentAnalysisSummary summary = developmentDataPort.getAnalysisSummary(source.getAnalysisId());
                    String displayName = summary != null ? summary.getRepositoryFullName() : "Unknown";
                    sources.add(new MetricSourceInfo(source.getAnalysisId(), summary != null ? summary.getName() : "Unknown", displayName));
                }
            }
        }
        return sources;
    }

    private Set<UUID> collectUniqueAnalysisIds(UUID teamId) {
        Set<UUID> descendantTeamIds = teamRepository.findDescendantTeamIds(teamId);
        Set<UUID> allTeamIds = new HashSet<>(descendantTeamIds);
        allTeamIds.add(teamId);

        Set<UUID> uniqueAnalysisIds = new HashSet<>();
        for (UUID tid : allTeamIds) {
            List<TeamMetricProvider> providers = providerRepository.findByTeamIdAndEnabledTrue(tid);
            for (TeamMetricProvider provider : providers) {
                List<TeamMetricSource> sources = providerRepository.findSourcesByProviderId(provider.getId());
                for (TeamMetricSource source : sources) {
                    if (Boolean.TRUE.equals(source.getEnabled()) && source.getAnalysisType() == AnalysisType.DEVELOPMENT) {
                        uniqueAnalysisIds.add(source.getAnalysisId());
                    }
                }
            }
        }
        return uniqueAnalysisIds;
    }

    // ==================== Helpers ====================

    private WidgetRequest buildRequest(String widgetType, DateRange dateRange) {
        TeamWidgetRequest request = new TeamWidgetRequest();
        request.setType(widgetType);
        request.setDateRange(dateRange);
        return request;
    }

    private DateRange buildDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null) startDate = LocalDate.now().minusDays(30);
        if (endDate == null) endDate = LocalDate.now();
        return new DateRange(startDate, endDate);
    }

    private boolean isBottleneckWidget(String widgetType) {
        return widgetType != null && widgetType.startsWith("BOTTLENECK.");
    }

    private TeamMetricsResponse emptyResponse(AggregationMethod method) {
        return new TeamMetricsResponse(null, List.of(), "REPOSITORY", method.name());
    }

    private record MetricSourceInfo(UUID analysisId, String name, String displayName) {}
    private record SourceResult(MetricSourceInfo sourceInfo, WidgetData data) {}
}
