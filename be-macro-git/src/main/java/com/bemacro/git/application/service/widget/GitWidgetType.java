package com.bemacro.git.application.service.widget;

import com.bemacro.widget.domain.WidgetType;

import com.bemacro.widget.domain.valueobject.VisualizationType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum GitWidgetType implements WidgetType {

    // Commit widgets
    GIT_COMMIT_LIST("GIT_COMMIT_LIST", "Commit List", "List of commits.", VisualizationType.TABLE),
    GIT_SUMMARY_SCORECARD("GIT_SUMMARY_SCORECARD", "Summary Scorecard", "Overall git summary metrics.", VisualizationType.SCORECARD),
    GIT_CODE_VOLUME("GIT_CODE_VOLUME", "Code Volume", "Code volume over time.", VisualizationType.CHART),
    GIT_ACTIVITY_TREND("GIT_ACTIVITY_TREND", "Activity Trend", "Git activity trend over time.", VisualizationType.CHART),
    GIT_FOLDER_IMPACT("GIT_FOLDER_IMPACT", "Folder Impact", "Impact analysis by folder.", VisualizationType.CHART),
    COMMIT_WORK_TYPE_BREAKDOWN("COMMIT_WORK_TYPE_BREAKDOWN", "Work Type Breakdown", "Breakdown of work by type.", VisualizationType.CHART),
    GIT_CONTRIBUTION_TREND("GIT_CONTRIBUTION_TREND", "Contribution Trend", "Trend of contributions over time.", VisualizationType.CHART),
    GIT_TOP_CONTRIBUTORS("GIT_TOP_CONTRIBUTORS", "Top Contributors", "Most active contributors.", VisualizationType.TABLE),

    // PR widgets
    GIT_PR_LIST("GIT_PR_LIST", "PR List", "List of pull requests.", VisualizationType.TABLE),
    GIT_PR_OVERVIEW("GIT_PR_OVERVIEW", "PR Overview", "Summary of pull requests.", VisualizationType.CHART),
    PR_SUMMARY_SCORECARD("PR_SUMMARY_SCORECARD", "PR Summary Scorecard", "PR summary metrics.", VisualizationType.SCORECARD),
    PR_ACTIVITY_TREND("PR_ACTIVITY_TREND", "PR Activity Trend", "PR activity over time.", VisualizationType.CHART),
    PR_CYCLE_TIME_CHART("PR_CYCLE_TIME_CHART", "PR Cycle Time", "PR cycle time distribution.", VisualizationType.CHART),
    PR_SIZE_DISTRIBUTION("PR_SIZE_DISTRIBUTION", "PR Size Distribution", "Distribution of PR sizes.", VisualizationType.CHART),
    PR_WORK_TYPE_BREAKDOWN("PR_WORK_TYPE_BREAKDOWN", "PR Work Type Breakdown", "PR work type breakdown.", VisualizationType.CHART),
    PR_CONTRIBUTION_TREND("PR_CONTRIBUTION_TREND", "PR Contribution Trend", "PR contribution trend.", VisualizationType.CHART),
    PR_OPEN_SUMMARY("PR_OPEN_SUMMARY", "Open PR Summary", "Summary of open pull requests.", VisualizationType.SCORECARD),

    // Review widgets
    REVIEW_WORKLOAD_DISTRIBUTION("REVIEW_WORKLOAD_DISTRIBUTION", "Review Workload", "Review workload distribution.", VisualizationType.CHART),
    REVIEW_TURNAROUND_TREND("REVIEW_TURNAROUND_TREND", "Review Turnaround Trend", "Review turnaround time trend.", VisualizationType.CHART),
    REVIEW_FIRST_PASS_DISTRIBUTION("REVIEW_FIRST_PASS_DISTRIBUTION", "First Pass Distribution", "First pass review distribution.", VisualizationType.CHART),
    REVIEW_COMMENT_SUMMARY("REVIEW_COMMENT_SUMMARY", "Review Comment Summary", "Summary of review comments.", VisualizationType.CHART),
    REVIEW_QUALITY_SCORE("REVIEW_QUALITY_SCORE", "Review Quality Score", "Review quality score.", VisualizationType.SCORECARD),
    REVIEW_PARTICIPATION_SUMMARY("REVIEW_PARTICIPATION_SUMMARY", "Review Participation", "Review participation summary.", VisualizationType.CHART),

    // Collaboration widgets
    COLLAB_NETWORK_SUMMARY("COLLAB_NETWORK_SUMMARY", "Collaboration Network", "Collaboration network summary.", VisualizationType.CHART),
    COLLAB_TOP_PAIRS("COLLAB_TOP_PAIRS", "Top Collaborating Pairs", "Most frequent collaborating pairs.", VisualizationType.TABLE),
    COLLAB_KNOWLEDGE_DISTRIBUTION("COLLAB_KNOWLEDGE_DISTRIBUTION", "Knowledge Distribution", "Knowledge distribution across team.", VisualizationType.CHART),
    COLLAB_CROSS_TEAM_RATE("COLLAB_CROSS_TEAM_RATE", "Cross-Team Review Rate", "Cross-team review rate.", VisualizationType.SCORECARD),

    // Commit widgets — new
    COMMIT_SIZE_DISTRIBUTION("COMMIT_SIZE_DISTRIBUTION", "Commit Size Distribution",
            "Distribution of commit sizes by lines changed.", VisualizationType.CHART),
    CHURN_RATE_TREND("CHURN_RATE_TREND", "Churn Rate Trend",
            "Churn percentage trend over time.", VisualizationType.CHART),
    WORK_TYPE_INVESTMENT_TREND("WORK_TYPE_INVESTMENT_TREND", "Work Type Investment Trend",
            "Stacked area showing work type ratio changes over time.", VisualizationType.CHART),
    FILE_HOTSPOT_RISK("FILE_HOTSPOT_RISK", "File Hotspot Risk",
            "High-change files with ownership risk scoring.", VisualizationType.TABLE),

    // PR widgets — new
    OPEN_PR_AGING("OPEN_PR_AGING", "Open PR Aging",
            "Age distribution of currently open pull requests.", VisualizationType.CHART),
    PR_THROUGHPUT("PR_THROUGHPUT", "PR Throughput",
            "Merged PRs per developer per week.", VisualizationType.SCORECARD),
    FIRST_TIME_PASS_RATE("FIRST_TIME_PASS_RATE", "First Time Pass Rate",
            "Percentage of PRs merged without changes requested.", VisualizationType.SCORECARD),
    MENTORSHIP_PATTERNS("MENTORSHIP_PATTERNS", "Mentorship Patterns",
            "Detects senior-to-junior review patterns.", VisualizationType.TABLE);

    private final String name;
    private final String title;
    private final String description;
    private final VisualizationType visualizationType;

    private static final String NAMESPACE = "GIT";

    @Override
    public String getNamespace() {
        return NAMESPACE;
    }

    @Override
    public String getFullType() {
        return NAMESPACE + "." + name;
    }
}
