package com.bemacro.specification.infrastructure.widget;

import com.bemacro.widget.domain.WidgetType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Widget types for Specification Analysis metrics.
 * Namespace: SPECIFICATION.
 */
@Getter
@RequiredArgsConstructor
public enum SpecificationWidgetType implements WidgetType {

    // === EXISTING ===
    PHASE_DISTRIBUTION("PHASE_DISTRIBUTION", "Work by Phase",
            "Distribution of work items across Backlog, In Progress, and Done"),
    ITEMS_BY_TYPE("ITEMS_BY_TYPE", "Items by Type",
            "Breakdown of work items by type (Story, Bug, Task, etc.)"),
    ITEMS_BY_STATE("ITEMS_BY_STATE", "Items by State",
            "Breakdown of work items by workflow state"),
    SPECIFICATION_SUMMARY("SPECIFICATION_SUMMARY", "Summary",
            "Total, Backlog, In Progress, Done, and Defect counts"),
    SPECIFICATION_ITEM_LIST("SPECIFICATION_ITEM_LIST", "Work Items",
            "List of work items with metrics, filtering, and sorting"),
    CYCLE_TIME_DISTRIBUTION("CYCLE_TIME_DISTRIBUTION", "Cycle Time Distribution",
            "Distribution of cycle times across work items"),
    LEAD_TIME_TREND("LEAD_TIME_TREND", "Lead Time Trend",
            "Trend of lead times over time"),

    // === Flow Time Metrics ===
    FLOW_TIME_SUMMARY("FLOW_TIME_SUMMARY", "Flow Time Summary",
            "Lead time, cycle time, and reaction time averages"),
    FLOW_TIME_BREAKDOWN("FLOW_TIME_BREAKDOWN", "Flow Time Breakdown",
            "Sub-component timing breakdown (pickup, dev, review, deploy)"),
    FLOW_TIME_TREND("FLOW_TIME_TREND", "Flow Time Trend",
            "Lead, cycle, and reaction time trend over time"),

    // === Board Health ===
    HEALTH_SCORE("HEALTH_SCORE", "Health Score",
            "Overall board health score with breakdown"),
    COLUMN_STATS("COLUMN_STATS", "Column Stats",
            "Per-column statistics including dwell time and WIP"),
    CFD("CFD", "Cumulative Flow Diagram",
            "Cumulative flow diagram showing items per phase over time"),

    // === Sprint/Velocity (Scrum) ===
    VELOCITY_TREND("VELOCITY_TREND", "Velocity Trend",
            "Committed vs completed story points per sprint"),
    SPRINT_SUMMARY("SPRINT_SUMMARY", "Sprint Summary",
            "Current sprint details and progress"),
    ESTIMATION_ACCURACY("ESTIMATION_ACCURACY", "Estimation Accuracy",
            "Estimation accuracy by story point size"),

    // === Throughput (Kanban/Both) ===
    THROUGHPUT_TREND("THROUGHPUT_TREND", "Throughput Trend",
            "Weekly completed item count"),

    // === Quality & Flow Issues ===
    DEFECT_SUMMARY("DEFECT_SUMMARY", "Defect Summary",
            "Defect rate, open bugs, and resolution time"),
    DEFECT_TREND("DEFECT_TREND", "Defect Trend",
            "Defect rate trend per period"),
    FIRST_TIME_PASS_RATE("FIRST_TIME_PASS_RATE", "First Time Pass Rate",
            "Percentage of items completed without regression"),
    REGRESSION_ANALYSIS("REGRESSION_ANALYSIS", "Regression Analysis",
            "State transition regressions with counts"),
    PING_PONG_ITEMS("PING_PONG_ITEMS", "Ping-Pong Items",
            "Items with high regression count"),
    STUCK_ITEMS("STUCK_ITEMS", "Stuck Items",
            "Items stuck in same column too long"),
    ZOMBIE_ITEMS("ZOMBIE_ITEMS", "Zombie Items",
            "Very old items with no recent activity"),

    // === Backlog Health ===
    BACKLOG_HEALTH("BACKLOG_HEALTH", "Backlog Health",
            "Backlog age distribution, churn, and quality metrics"),
    BLOCKED_ITEMS("BLOCKED_ITEMS", "Blocked Items",
            "Items currently in wait/blocked statuses"),

    // === Advanced Flow ===
    HANDOFF_ANALYSIS("HANDOFF_ANALYSIS", "Handoff Analysis",
            "Assignee handoff distribution and correlation with cycle time");

    private final String name;
    private final String title;
    private final String description;

    @Override
    public String getNamespace() {
        return "SPECIFICATION";
    }
}
