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
    GIT_FOLDER_IMPACT("GIT_FOLDER_IMPACT", "Folder Impact", "Commit and line impact by folder (most affected areas)."),

    // PR Health Widgets
    PR_CYCLE_TIME_CHART("PR_CYCLE_TIME_CHART", "Cycle Time Breakdown",
            "Average time spent in each phase: Pickup, Review, Merge."),
    PR_SIZE_DISTRIBUTION("PR_SIZE_DISTRIBUTION", "PR Size Distribution",
            "Distribution of PRs by size category (Small, Medium, Large, XLarge)."),
    PR_OPEN_SUMMARY("PR_OPEN_SUMMARY", "Open PRs Summary",
            "Summary of currently open PRs with average age and oldest PR."),
    PR_ACTIVITY_TREND("PR_ACTIVITY_TREND", "PR Activity Trend",
            "Trend of PRs opened, merged, and closed over time."),

    // Review Quality Widgets
    REVIEW_PARTICIPATION_SUMMARY("REVIEW_PARTICIPATION_SUMMARY", "Review Participation",
            "Summary of review participation metrics: reviewers per PR, first pass approval rate."),
    REVIEW_WORKLOAD_DISTRIBUTION("REVIEW_WORKLOAD_DISTRIBUTION", "Reviewer Workload",
            "Distribution of review workload across team members."),
    REVIEW_TURNAROUND_TREND("REVIEW_TURNAROUND_TREND", "Review Turnaround Trend",
            "Trend of pickup time and review time over the selected period."),
    REVIEW_FIRST_PASS_DISTRIBUTION("REVIEW_FIRST_PASS_DISTRIBUTION", "First Pass Approval",
            "Distribution of PRs approved on first pass vs requiring changes."),
    REVIEW_COMMENT_SUMMARY("REVIEW_COMMENT_SUMMARY", "Review Comments",
            "Summary of review comment activity and author response times."),
    REVIEW_QUALITY_SCORE("REVIEW_QUALITY_SCORE", "Review Quality Score",
            "Composite score measuring overall review quality."),

    // Team Collaboration Widgets
    COLLAB_NETWORK_SUMMARY("COLLAB_NETWORK_SUMMARY", "Collaboration Network",
            "Network of author-reviewer relationships showing who collaborates with whom."),
    COLLAB_CROSS_TEAM_RATE("COLLAB_CROSS_TEAM_RATE", "Cross-Team Reviews",
            "Rate of PRs reviewed by members outside the author's team."),
    COLLAB_KNOWLEDGE_DISTRIBUTION("COLLAB_KNOWLEDGE_DISTRIBUTION", "Knowledge Distribution",
            "Bus factor and file ownership distribution across team."),
    COLLAB_TOP_PAIRS("COLLAB_TOP_PAIRS", "Top Collaborators",
            "Most active collaboration pairs based on review interactions.");

    private final String name;
    private final String title;
    private final String description;

    @Override
    public String getNamespace() {
        return "GIT";
    }
}
