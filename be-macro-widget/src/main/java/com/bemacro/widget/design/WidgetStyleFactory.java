package com.bemacro.widget.design;

import com.bemacro.widget.design.WidgetStyleConfig.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Factory for creating widget style configurations.
 * Provides consistent styling across all widgets.
 */
public final class WidgetStyleFactory {

    private WidgetStyleFactory() {}

    // =============================================================================
    // HEALTH STATUS COLORS
    // =============================================================================

    public static Map<String, ColorConfig.StatusColor> getHealthStatusColors() {
        Map<String, ColorConfig.StatusColor> colors = new LinkedHashMap<>();

        colors.put("EXCELLENT", ColorConfig.StatusColor.builder()
                .main("#10B981").background("#ECFDF5").text("#065F46").build());
        colors.put("GOOD", ColorConfig.StatusColor.builder()
                .main("#22C55E").background("#F0FDF4").text("#166534").build());
        colors.put("WARNING", ColorConfig.StatusColor.builder()
                .main("#F59E0B").background("#FFFBEB").text("#92400E").build());
        colors.put("CRITICAL", ColorConfig.StatusColor.builder()
                .main("#EF4444").background("#FEF2F2").text("#991B1B").build());
        colors.put("NEEDS_WORK", ColorConfig.StatusColor.builder()
                .main("#F97316").background("#FFF7ED").text("#9A3412").build());
        colors.put("UNKNOWN", ColorConfig.StatusColor.builder()
                .main("#6B7280").background("#F9FAFB").text("#374151").build());

        return colors;
    }

    // =============================================================================
    // CHART SERIES COLORS
    // =============================================================================

    public static List<String> getDefaultSeriesColors() {
        return List.of(
                "#3B82F6",  // Blue
                "#8B5CF6",  // Violet
                "#EC4899",  // Pink
                "#F59E0B",  // Amber
                "#10B981",  // Emerald
                "#6366F1",  // Indigo
                "#14B8A6",  // Teal
                "#F97316"   // Orange
        );
    }

    // =============================================================================
    // PR HEALTH TAB STYLES
    // =============================================================================

    /**
     * Cycle Time Chart - Stacked Bar
     */
    public static WidgetStyleConfig cycleTimeChartStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(12)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("BAR_CHART_STACKED")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .seriesColors(List.of("#3B82F6", "#8B5CF6", "#10B981"))
                        .categoryColors(Map.of(
                                "pickup", "#3B82F6",
                                "review", "#8B5CF6",
                                "merge", "#10B981"
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(true)  // Lower cycle time is better
                                .build())
                        .build())
                .filters(List.of(
                        FilterConfig.builder()
                                .key("calculationMethod")
                                .label("Calculation")
                                .type("select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("AVERAGE").label("Average").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("MEDIAN").label("Median").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("P90").label("P90").build()
                                ))
                                .defaultValue("AVERAGE")
                                .build(),
                        FilterConfig.builder()
                                .key("prSize")
                                .label("PR Size")
                                .type("multi_select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("SMALL").label("Small").color("#22C55E").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("MEDIUM").label("Medium").color("#3B82F6").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("LARGE").label("Large").color("#F59E0B").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("XLARGE").label("XLarge").color("#EF4444").build()
                                ))
                                .build()
                ))
                .chart(ChartConfig.builder()
                        .type("bar")
                        .stacked(true)
                        .showLegend(true)
                        .legendPosition("bottom")
                        .showGrid(true)
                        .showTooltip(true)
                        .animate(true)
                        .yAxis(ChartConfig.AxisConfig.builder()
                                .label("Hours")
                                .format("duration")
                                .min(0.0)
                                .build())
                        .benchmarks(List.of(
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Elite (<26h)")
                                        .value(26)
                                        .color("#22C55E")
                                        .dashPattern("dashed")
                                        .build(),
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Good (<72h)")
                                        .value(72)
                                        .color("#F59E0B")
                                        .dashPattern("dashed")
                                        .build()
                        ))
                        .build())
                .interactions(InteractionConfig.builder()
                        .drillDownEnabled(true)
                        .drillDownTarget("PR_LIST")
                        .exportEnabled(true)
                        .exportFormats(List.of("csv", "xlsx"))
                        .build())
                .build();
    }

    /**
     * PR Size Distribution - Donut Chart
     */
    public static WidgetStyleConfig prSizeDistributionStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("DONUT_CHART")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "small", "#22C55E",
                                "medium", "#3B82F6",
                                "large", "#F59E0B",
                                "xlarge", "#EF4444"
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(true)  // Lower oversized % is better
                                .build())
                        .build())
                .chart(ChartConfig.builder()
                        .type("donut")
                        .showLegend(true)
                        .legendPosition("right")
                        .showTooltip(true)
                        .animate(true)
                        .build())
                .interactions(InteractionConfig.builder()
                        .drillDownEnabled(true)
                        .drillDownTarget("PR_LIST")
                        .build())
                .build();
    }

    /**
     * PR Activity Trend - Line Chart
     */
    public static WidgetStyleConfig prActivityTrendStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(12)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("LINE_CHART")
                        .build())
                .colors(ColorConfig.builder()
                        .seriesColors(List.of("#3B82F6", "#22C55E", "#EF4444"))
                        .categoryColors(Map.of(
                                "opened", "#3B82F6",
                                "merged", "#22C55E",
                                "closed", "#EF4444"
                        ))
                        .build())
                .filters(List.of(
                        FilterConfig.builder()
                                .key("granularity")
                                .label("Group By")
                                .type("select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("DAY").label("Day").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("WEEK").label("Week").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("MONTH").label("Month").build()
                                ))
                                .defaultValue("WEEK")
                                .build()
                ))
                .chart(ChartConfig.builder()
                        .type("line")
                        .showLegend(true)
                        .legendPosition("top")
                        .showGrid(true)
                        .showTooltip(true)
                        .animate(true)
                        .xAxis(ChartConfig.AxisConfig.builder()
                                .format("date")
                                .build())
                        .yAxis(ChartConfig.AxisConfig.builder()
                                .label("Count")
                                .format("number")
                                .min(0.0)
                                .build())
                        .build())
                .build();
    }

    /**
     * Open PRs Summary - Scorecard
     */
    public static WidgetStyleConfig openPrsSummaryStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(1)
                        .minHeight(200)
                        .padding(20)
                        .visualizationType("SCORECARD_GROUP")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "fresh", "#22C55E",    // < 7 days
                                "aging", "#F59E0B",   // 7-14 days
                                "stale", "#EF4444"    // > 14 days
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(true)  // Lower open PRs is better
                                .build())
                        .build())
                .interactions(InteractionConfig.builder()
                        .drillDownEnabled(true)
                        .drillDownTarget("OPEN_PR_LIST")
                        .build())
                .build();
    }

    // =============================================================================
    // REVIEW QUALITY TAB STYLES
    // =============================================================================

    /**
     * First Pass Approval Distribution - Donut
     */
    public static WidgetStyleConfig firstPassDistributionStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("DONUT_CHART")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "firstPassApproved", "#22C55E",
                                "changesRequested", "#F59E0B",
                                "noReview", "#9CA3AF"
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(false)  // Higher first pass rate is better
                                .build())
                        .build())
                .chart(ChartConfig.builder()
                        .type("donut")
                        .showLegend(true)
                        .legendPosition("right")
                        .showTooltip(true)
                        .animate(true)
                        .benchmarks(List.of(
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Target: >80%")
                                        .value(80)
                                        .color("#22C55E")
                                        .build()
                        ))
                        .build())
                .build();
    }

    /**
     * Reviewer Workload Distribution - Bar Chart
     */
    public static WidgetStyleConfig reviewerWorkloadStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("BAR_CHART_HORIZONTAL")
                        .build())
                .colors(ColorConfig.builder()
                        .seriesColors(getDefaultSeriesColors())
                        .categoryColors(Map.of(
                                "balanced", "#22C55E",
                                "moderate", "#F59E0B",
                                "unbalanced", "#EF4444"
                        ))
                        .build())
                .filters(List.of(
                        FilterConfig.builder()
                                .key("topN")
                                .label("Show Top")
                                .type("select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("5").label("Top 5").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("10").label("Top 10").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("ALL").label("All").build()
                                ))
                                .defaultValue("10")
                                .build()
                ))
                .chart(ChartConfig.builder()
                        .type("bar")
                        .showLegend(false)
                        .showGrid(true)
                        .showTooltip(true)
                        .animate(true)
                        .xAxis(ChartConfig.AxisConfig.builder()
                                .label("Reviews")
                                .format("number")
                                .build())
                        .build())
                .build();
    }

    /**
     * Review Quality Score - Gauge
     */
    public static WidgetStyleConfig reviewQualityScoreStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("GAUGE")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "excellent", "#10B981",
                                "good", "#22C55E",
                                "warning", "#F59E0B",
                                "poor", "#EF4444",
                                "participation", "#3B82F6",
                                "turnaround", "#8B5CF6",
                                "firstPass", "#22C55E",
                                "commentDepth", "#F59E0B"
                        ))
                        .build())
                .chart(ChartConfig.builder()
                        .type("gauge")
                        .showTooltip(true)
                        .animate(true)
                        .yAxis(ChartConfig.AxisConfig.builder()
                                .min(0.0)
                                .max(100.0)
                                .build())
                        .build())
                .build();
    }

    // =============================================================================
    // TEAM COLLABORATION TAB STYLES
    // =============================================================================

    /**
     * Cross-Team Reviews - Donut
     */
    public static WidgetStyleConfig crossTeamReviewsStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("DONUT_CHART")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "crossTeam", "#8B5CF6",
                                "sameTeam", "#3B82F6",
                                "noReview", "#9CA3AF"
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(false)  // Higher cross-team is better
                                .build())
                        .build())
                .chart(ChartConfig.builder()
                        .type("donut")
                        .showLegend(true)
                        .legendPosition("right")
                        .showTooltip(true)
                        .animate(true)
                        .benchmarks(List.of(
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Target: >20%")
                                        .value(20)
                                        .color("#22C55E")
                                        .build()
                        ))
                        .build())
                .build();
    }

    /**
     * Collaboration Network - Network Graph
     */
    public static WidgetStyleConfig collaborationNetworkStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(12)
                        .rows(4)
                        .minHeight(480)
                        .padding(20)
                        .visualizationType("NETWORK_GRAPH")
                        .build())
                .colors(ColorConfig.builder()
                        .categoryColors(Map.of(
                                "nodeDefault", "#3B82F6",
                                "nodeHighlighted", "#8B5CF6",
                                "nodeIsolated", "#9CA3AF",
                                "nodeHighActivity", "#22C55E",
                                "edgeDefault", "#CBD5E1",
                                "edgeBidirectional", "#8B5CF6",
                                "edgeStrong", "#3B82F6",
                                "edgeWeak", "#E2E8F0"
                        ))
                        .build())
                .filters(List.of(
                        FilterConfig.builder()
                                .key("minConnections")
                                .label("Min Connections")
                                .type("select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("1").label("1+").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("3").label("3+").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("5").label("5+").build()
                                ))
                                .defaultValue("1")
                                .build(),
                        FilterConfig.builder()
                                .key("showIsolated")
                                .label("Show Isolated")
                                .type("checkbox")
                                .defaultValue(true)
                                .build()
                ))
                .chart(ChartConfig.builder()
                        .type("network")
                        .showTooltip(true)
                        .animate(true)
                        .build())
                .interactions(InteractionConfig.builder()
                        .drillDownEnabled(true)
                        .drillDownTarget("CONTRIBUTOR_DETAIL")
                        .build())
                .build();
    }

    /**
     * Knowledge Distribution - Gauge with List
     */
    public static WidgetStyleConfig knowledgeDistributionStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(12)
                        .rows(3)
                        .minHeight(400)
                        .padding(20)
                        .visualizationType("GAUGE_WITH_LIST")
                        .build())
                .colors(ColorConfig.builder()
                        .healthColors(getHealthStatusColors())
                        .categoryColors(Map.of(
                                "healthy", "#22C55E",
                                "knowledgeIsland", "#EF4444",
                                "lowOwnership", "#F59E0B",
                                "orphaned", "#6B7280"
                        ))
                        .build())
                .chart(ChartConfig.builder()
                        .type("gauge")
                        .showTooltip(true)
                        .animate(true)
                        .yAxis(ChartConfig.AxisConfig.builder()
                                .min(0.0)
                                .max(100.0)
                                .build())
                        .benchmarks(List.of(
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Target: 2.0 contributors/file")
                                        .value(2.0)
                                        .color("#3B82F6")
                                        .build()
                        ))
                        .build())
                .table(TableConfig.builder()
                        .pageSize(5)
                        .sortable(true)
                        .columns(List.of(
                                TableConfig.ColumnConfig.builder()
                                        .key("filePath").label("File").type("text").width(300).build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("riskType").label("Risk").type("status").width(120).build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("primaryOwner").label("Owner").type("avatar").width(150).build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("ownershipPercent").label("Ownership").type("percentage").width(100).build()
                        ))
                        .build())
                .build();
    }

    /**
     * Top Collaborators - Leaderboard
     */
    public static WidgetStyleConfig topCollaboratorsStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(6)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("LEADERBOARD")
                        .build())
                .colors(ColorConfig.builder()
                        .categoryColors(Map.of(
                                "rankGold", "#F59E0B",
                                "rankSilver", "#9CA3AF",
                                "rankBronze", "#D97706",
                                "rankDefault", "#6B7280",
                                "mutual", "#22C55E",
                                "oneWay", "#3B82F6"
                        ))
                        .build())
                .filters(List.of(
                        FilterConfig.builder()
                                .key("sortBy")
                                .label("Sort By")
                                .type("select")
                                .options(List.of(
                                        FilterConfig.FilterOption.builder()
                                                .value("prCount").label("PR Count").build(),
                                        FilterConfig.FilterOption.builder()
                                                .value("score").label("Collaboration Score").build()
                                ))
                                .defaultValue("score")
                                .build()
                ))
                .table(TableConfig.builder()
                        .pageSize(5)
                        .sortable(true)
                        .rowHoverColor("#F3F4F6")
                        .headerBgColor("#F9FAFB")
                        .columns(List.of(
                                TableConfig.ColumnConfig.builder()
                                        .key("rank").label("Rank").type("number").width(60).align("center").build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("pair").label("Pair").type("text").width(200).build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("prCount").label("PRs").type("number").width(80).align("right").sortable(true).build(),
                                TableConfig.ColumnConfig.builder()
                                        .key("type").label("Type").type("status").width(100).build()
                        ))
                        .build())
                .build();
    }

    /**
     * Review Turnaround Trend - Line Chart
     */
    public static WidgetStyleConfig reviewTurnaroundTrendStyle() {
        return WidgetStyleConfig.builder()
                .layout(LayoutConfig.builder()
                        .columns(12)
                        .rows(2)
                        .minHeight(320)
                        .padding(20)
                        .visualizationType("LINE_CHART")
                        .build())
                .colors(ColorConfig.builder()
                        .seriesColors(List.of("#3B82F6", "#8B5CF6", "#6366F1"))
                        .categoryColors(Map.of(
                                "pickupTime", "#3B82F6",
                                "reviewTime", "#8B5CF6",
                                "totalTime", "#6366F1"
                        ))
                        .trend(ColorConfig.TrendColorConfig.builder()
                                .positive("#22C55E")
                                .negative("#EF4444")
                                .neutral("#6B7280")
                                .lowerIsBetter(true)
                                .build())
                        .build())
                .chart(ChartConfig.builder()
                        .type("line")
                        .showLegend(true)
                        .legendPosition("top")
                        .showGrid(true)
                        .showTooltip(true)
                        .animate(true)
                        .xAxis(ChartConfig.AxisConfig.builder()
                                .format("date")
                                .build())
                        .yAxis(ChartConfig.AxisConfig.builder()
                                .label("Hours")
                                .format("duration")
                                .min(0.0)
                                .build())
                        .benchmarks(List.of(
                                ChartConfig.BenchmarkLine.builder()
                                        .label("Elite Pickup (<8h)")
                                        .value(8)
                                        .color("#22C55E")
                                        .dashPattern("dashed")
                                        .build()
                        ))
                        .build())
                .build();
    }
}
