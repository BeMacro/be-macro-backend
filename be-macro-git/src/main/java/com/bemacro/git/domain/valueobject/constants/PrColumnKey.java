package com.bemacro.git.domain.valueobject.constants;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PrColumnKey implements ColumnKey {
    ID("id", "ID"),
    NUMBER("number", "#"),
    TITLE("title", "Title"),
    AUTHOR("author", "Author"),
    STATE("state", "State"),
    CREATED_AT("createdAt", "Created"),
    MERGED_AT("mergedAt", "Merged"),
    TIME_TO_MERGE("timeToMerge", "Time to Merge (h)"),
    CYCLE_TIME("cycleTime", "Cycle Time"),
    CYCLE_TIME_HOURS("cycleTimeHours", "Cycle Time (h)"),
    PICKUP_HOURS("pickupHours", "Pickup (h)"),
    REVIEW_HOURS("reviewHours", "Review (h)"),
    MERGE_HOURS("mergeHours", "Merge (h)"),
    TOTAL_HOURS("totalHours", "Total (h)"),
    CODING_HOURS("codingTime", "Coding Time (h)"),
    TIME_TO_FIRST_REVIEW("timeToFirstReview", "Time to First Review (h)"),
    REVIEW_ROUNDS("reviewRounds", "Review Rounds"),
    FIRST_PASS("firstPassApproval", "First Pass"),
    SIZE("size", "Size"),
    SIZE_CATEGORY("sizeCategory", "Size"),
    IMPACT_SCORE("impactScore", "Impact Score"),
    CONTRIBUTION_SCORE("contributionScore", "Contribution Score"),
    FILES_CHANGED("filesChanged", "Files"),
    COMMITS("commitCount", "Commits"),
    TOTAL_ADDITIONS("totalAdditions", "Additions"),
    TOTAL_DELETIONS("totalDeletions", "Deletions"),
    NET_LINES("netLines", "Net Lines"),
    WORK_TYPE("workType", "Work Type"),
    REVEIWER_COUNT("reviewerCount", "Reviewers"),
    TOTAL_COMMENTS("totalComments", "Comments"),
    AGE_DAYS("ageDays", "Age (days)"),
    DRAFT("draft", "Draft");

    private final String key;
    private final String label;
}
