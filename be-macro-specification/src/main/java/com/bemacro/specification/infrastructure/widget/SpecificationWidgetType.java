package com.bemacro.specification.infrastructure.widget;
import com.bemacro.widget.domain.WidgetType;
import lombok.AllArgsConstructor;
import lombok.Getter;
@Getter @AllArgsConstructor
public enum SpecificationWidgetType implements WidgetType {
    SPEC_SUMMARY("SUMMARY", "Summary", "Overview", "SCORECARD"),
    SPEC_ITEMS_BY_STATE("ITEMS_BY_STATE", "Items by State", "By State", "CHART"),
    SPEC_ITEMS_BY_TYPE("ITEMS_BY_TYPE", "Items by Type", "By Type", "CHART"),
    SPEC_VELOCITY_TREND("VELOCITY_TREND", "Velocity Trend", "Velocity", "CHART"),
    SPEC_SPRINT_SUMMARY("SPRINT_SUMMARY", "Sprint Summary", "Sprint", "TABLE"),
    SPEC_ESTIMATION_ACCURACY("ESTIMATION_ACCURACY", "Estimation Accuracy", "Accuracy", "CHART"),
    SPEC_COLUMN_STATS("COLUMN_STATS", "Column Stats", "Stats", "CHART"),
    SPEC_FLOW_TIME_BREAKDOWN("FLOW_TIME_BREAKDOWN", "Flow Time Breakdown", "Flow", "CHART"),
    SPEC_FLOW_TIME_SUMMARY("FLOW_TIME_SUMMARY", "Flow Time Summary", "Flow", "SCORECARD"),
    SPEC_BACKLOG_HEALTH("BACKLOG_HEALTH", "Backlog Health", "Health", "CHART"),
    SPEC_HEALTH_SCORE("HEALTH_SCORE", "Health Score", "Health", "SCORECARD"),
    SPEC_LEAD_TIME_TREND("LEAD_TIME_TREND", "Lead Time Trend", "Lead", "CHART"),
    SPEC_PHASE_DISTRIBUTION("PHASE_DISTRIBUTION", "Phase Distribution", "Phase", "CHART"),
    SPEC_DEFECT_SUMMARY("DEFECT_SUMMARY", "Defect Summary", "Defect", "CHART"),
    SPEC_CFD("CFD", "CFD", "CFD", "CHART"),
    SPEC_THROUGHPUT_TREND("THROUGHPUT_TREND", "Throughput Trend", "Throughput", "CHART"),
    SPEC_FLOW_TIME_TREND("FLOW_TIME_TREND", "Flow Time Trend", "Flow", "CHART"),
    SPEC_FIRST_TIME_PASS_RATE("FIRST_TIME_PASS_RATE", "First Pass Rate", "Pass", "CHART"),
    SPEC_CYCLE_TIME_DISTRIBUTION("CYCLE_TIME_DISTRIBUTION", "Cycle Time", "Cycle", "CHART"),
    SPEC_HANDOFF_ANALYSIS("HANDOFF_ANALYSIS", "Handoff Analysis", "Handoff", "CHART"),
    REGRESSION_ANALYSIS("REGRESSION_ANALYSIS", "Regression", "Regression", "CHART"),
    STUCK_ITEMS("STUCK_ITEMS", "Stuck Items", "Stuck", "TABLE"),
    SPECIFICATION_ITEM_LIST("SPECIFICATION_ITEM_LIST", "Item List", "List", "TABLE"),
    PING_PONG_ITEMS("PING_PONG_ITEMS", "Ping Pong", "Ping Pong", "TABLE"),
    ZOMBIE_ITEMS("ZOMBIE_ITEMS", "Zombie Items", "Zombie", "TABLE"),
    BLOCKED_ITEMS("BLOCKED_ITEMS", "Blocked Items", "Blocked", "TABLE"),
    DEFECT_TREND("DEFECT_TREND", "Defect Trend", "Trend", "CHART");
    private final String name;
    private final String title;
    private final String description;
    private final String visualizationType;
    private static final String NAMESPACE = "SPECIFICATION";
    @Override public String getNamespace() { return NAMESPACE; }
    @Override public String getFullType() { return NAMESPACE + "_" + name; }
}
