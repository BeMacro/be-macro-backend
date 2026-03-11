package com.bemacro.git.domain.valueobject.constants;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PullRequestColumnKey implements ColumnKey {
    NUMBER("number", "#"),
    TITLE("title", "Title"),
    AUTHOR("author", "Author"),
    STATE("state", "State"),
    CREATED_AT("createdAt", "Created"),
    UPDATED_AT("updatedAt", "Updated"),
    MERGED_AT("mergedAt", "Merged At"),
    CLOSED_AT("closedAt", "Closed At"),
    TIME_TO_MERGE("timeToMerge", "Time to Merge (h)"),
    REVIEW_ROUNDS("reviewRounds", "Rounds"),
    COMMITS("commits", "Commits"),
    SIZE("size", "Size"),
    SCORE("score", "Score"),
    FILES_CHANGED("filesChanged", "Files"),
    ADDITIONS("additions", "Additions"),
    DELETIONS("deletions", "Deletions"),
    PICKUP_HOURS("pickupHours", "Pickup (h)"),
    REVIEW_HOURS("reviewHours", "Review (h)"),
    MERGE_HOURS("mergeHours", "Merge (h)"),
    TOTAL_HOURS("totalHours", "Total (h)"),
    AVG_WAIT_TIME("avgWaitTime", "Avg Wait (h)"),
    AVG_REVIEW_TIME("avgReviewTime", "Avg Review (h)"),
    EFFICIENCY("efficiency", "Efficiency %"),
    TIME_TO_FIRST_REVIEW("timeToFirstReview", "First Review (h)"),
    WEB_URL("webUrl", "URL");

    private final String key;
    private final String label;
}
