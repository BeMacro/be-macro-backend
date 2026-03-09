package com.bemacro.git.application.service.widget;
import com.bemacro.widget.domain.WidgetType;
import lombok.AllArgsConstructor;
import lombok.Getter;
@Getter @AllArgsConstructor
public enum GitWidgetType implements WidgetType {
    GIT_COMMIT_WORK_TYPE_BREAKDOWN("COMMIT_WORK_TYPE_BREAKDOWN", "Work Type Breakdown", "Breakdown of work by type.", "CHART"),
    GIT_TOP_CONTRIBUTORS("TOP_CONTRIBUTORS", "Top Contributors", "Most active contributors.", "TABLE"),
    GIT_CONTRIBUTION_TREND("CONTRIBUTION_TREND", "Contribution Trend", "Trend of contributions over time.", "CHART"),
    GIT_PR_OVERVIEW("PR_OVERVIEW", "PR Overview", "Summary of pull requests.", "CHART");
    private final String name;
    private final String title;
    private final String description;
    private final String visualizationType;
    private static final String NAMESPACE = "GIT";
    @Override public String getNamespace() { return NAMESPACE; }
    @Override public String getFullType() { return NAMESPACE + "_" + name; }
}
