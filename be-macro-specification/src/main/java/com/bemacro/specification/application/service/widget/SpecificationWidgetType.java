package com.bemacro.specification.application.service.widget;

import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SpecificationWidgetType implements WidgetType {
    SPEC_SUMMARY("SPECIFICATION_SUMMARY", "Summary", "Overview", VisualizationType.SCORECARD),
    SPEC_ITEMS_BY_STATE("ITEMS_BY_STATE", "Items by State", "By State", VisualizationType.CHART),
    SPEC_ITEMS_BY_TYPE("ITEMS_BY_TYPE", "Items by Type", "By Type", VisualizationType.CHART),
    SPEC_VELOCITY_TREND("VELOCITY_TREND", "Velocity Trend", "Velocity", VisualizationType.CHART),
    SPEC_SPRINT_SUMMARY("SPRINT_SUMMARY", "Sprint Summary", "Sprint", VisualizationType.TABLE),
    SPEC_ESTIMATION_ACCURACY("ESTIMATION_ACCURACY", "Estimation Accuracy", "Accuracy", VisualizationType.CHART),
    SPEC_COLUMN_STATS("COLUMN_STATS", "Column Stats", "Stats", VisualizationType.CHART),
    SPEC_FLOW_TIME_BREAKDOWN("FLOW_TIME_BREAKDOWN", "Flow Time Breakdown", "Flow", VisualizationType.CHART),
    SPEC_FLOW_TIME_SUMMARY("FLOW_TIME_SUMMARY", "Flow Time Summary", "Flow", VisualizationType.SCORECARD),
    SPEC_BACKLOG_HEALTH("BACKLOG_HEALTH", "Backlog Health", "Health", VisualizationType.CHART),
    SPEC_HEALTH_SCORE("HEALTH_SCORE", "Health Score", "Health", VisualizationType.SCORECARD),
    SPEC_LEAD_TIME_TREND("LEAD_TIME_TREND", "Lead Time Trend", "Lead", VisualizationType.CHART),
    SPEC_PHASE_DISTRIBUTION("PHASE_DISTRIBUTION", "Phase Distribution", "Phase", VisualizationType.CHART),
    SPEC_DEFECT_SUMMARY("DEFECT_SUMMARY", "Defect Summary", "Defect", VisualizationType.CHART),
    SPEC_CFD("CFD", "CFD", "CFD", VisualizationType.CHART),
    SPEC_THROUGHPUT_TREND("THROUGHPUT_TREND", "Throughput Trend", "Throughput", VisualizationType.CHART),
    SPEC_FLOW_TIME_TREND("FLOW_TIME_TREND", "Flow Time Trend", "Flow", VisualizationType.CHART),
    SPEC_FIRST_TIME_PASS_RATE("FIRST_TIME_PASS_RATE", "First Pass Rate", "Pass", VisualizationType.CHART),
    SPEC_CYCLE_TIME_DISTRIBUTION("CYCLE_TIME_DISTRIBUTION", "Cycle Time", "Cycle", VisualizationType.CHART),
    SPEC_HANDOFF_ANALYSIS("HANDOFF_ANALYSIS", "Handoff Analysis", "Handoff", VisualizationType.CHART),
    REGRESSION_ANALYSIS("REGRESSION_ANALYSIS", "Regression", "Regression", VisualizationType.CHART),
    STUCK_ITEMS("STUCK_ITEMS", "Stuck Items", "Stuck", VisualizationType.TABLE),
    SPECIFICATION_ITEM_LIST("SPECIFICATION_ITEM_LIST", "Item List", "List", VisualizationType.TABLE),
    PING_PONG_ITEMS("PING_PONG_ITEMS", "Ping Pong", "Ping Pong", VisualizationType.TABLE),
    ZOMBIE_ITEMS("ZOMBIE_ITEMS", "Zombie Items", "Zombie", VisualizationType.TABLE),
    BLOCKED_ITEMS("BLOCKED_ITEMS", "Blocked Items", "Blocked", VisualizationType.TABLE),
    DEFECT_TREND("DEFECT_TREND", "Defect Trend", "Trend", VisualizationType.CHART);

    private final String name;
    private final String title;
    private final String description;
    private final VisualizationType visualizationType;
    private static final String NAMESPACE = "SPECIFICATION";

    @Override
    public String getNamespace() {
        return NAMESPACE;
    }

    @Override
    public String getFullType() {
        return NAMESPACE + "." + name;
    }
}
