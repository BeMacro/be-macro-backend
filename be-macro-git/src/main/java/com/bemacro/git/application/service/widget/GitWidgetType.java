package com.bemacro.git.application.service.widget;

import com.bemacro.widget.domain.WidgetType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Enumeration of all Git-related widgets.
 */
@Getter
@RequiredArgsConstructor
public enum GitWidgetType implements WidgetType {

    COMMIT_WORK_TYPE_BREAKDOWN("COMMIT_WORK_TYPE_BREAKDOWN", "Work Type Breakdown",
            "Breakdown of work types (New Work, Legacy Refactor, Help Others, Churn)"),
    GIT_CONTRIBUTION_TREND("GIT_CONTRIBUTION_TREND", "Contribution Impact Trend",
            "Trend of value creation (Impact Score) over time."),
    GIT_CODE_VOLUME("GIT_CODE_VOLUME", "Code Volume", "Volume of code added vs deleted over time."),
    GIT_SUMMARY_SCORECARD("GIT_SUMMARY_SCORECARD", "Total Impact Score",
            "Sum of impact score for the selected period."),

    // PR Widgets (based on commit metrics)
    PR_WORK_TYPE_BREAKDOWN("PR_WORK_TYPE_BREAKDOWN", "PR Work Type Breakdown",
            "Breakdown of work types (New Work, Legacy Refactor, Help Others, Churn) for Pull Requests"),
    PR_CONTRIBUTION_TREND("PR_CONTRIBUTION_TREND", "PR Contribution Trend",
            "Trend of value creation (Impact Score) from Pull Requests over time."),
    PR_SUMMARY_SCORECARD("PR_SUMMARY_SCORECARD", "Total PR Impact Score",
            "Sum of PR impact score for the selected period."),

    // New widgets
    GIT_PR_LIST("GIT_PR_LIST", "Pull Requests", "List of Pull Requests within the selected period."),
    GIT_COMMIT_LIST("GIT_COMMIT_LIST", "Commits", "List of Commits within the selected period."),
    GIT_ACTIVITY_TREND("GIT_ACTIVITY_TREND", "Activity Trend", "Daily Volume of Commits and Pull Requests."),
    GIT_TOP_CONTRIBUTORS("GIT_TOP_CONTRIBUTORS", "Top Contributors", "Contributors ranked by Impact Score."),
    GIT_PR_OVERVIEW("GIT_PR_OVERVIEW", "PR Throughput", "Number of Pull Requests merged in the selected period."),
    GIT_FOLDER_IMPACT("GIT_FOLDER_IMPACT", "Folder Impact", "Commit and line impact by folder (most affected areas).");

    private final String name;
    private final String title;
    private final String description;

    @Override
    public String getNamespace() {
        return "GIT";
    }
}
