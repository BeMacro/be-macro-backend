package com.bemacro.git.domain.valueobject.constants;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Constants for table column keys.
 */
@Getter
@RequiredArgsConstructor
public enum TableColumnKey implements ColumnKey {
    ID("id", "ID"),
    SHORT_SHA("shortSha", "SHA"),
    MESSAGE("message", "Message"),
    AUTHOR("author", "Author"),
    DATE("date", "Date"),
    FILES("files", "Files"),
    IMPACT("impact", "Impact"),
    ADDITIONS("additions", "Additions"),
    DELETIONS("deletions", "Deletions"),
    WORK_TYPE("workType", "Work Type"),
    TITLE("title", "Title"),
    STATE("state", "State"),
    CREATED_AT("createdAt", "Created"),
    TIME_TO_MERGE("timeToMerge", "Time to Merge (h)"),
    REVIEW_ROUNDS("reviewRounds", "Rounds"),
    SIZE("size", "Size"),
    SCORE("score", "Score"),
    COMMITS("commits", "Commits"),
    PRS("prs", "PRs"),
    NUMBER("number", "#"),
    MERGED_AT("mergedAt", "Merged At"),
    CYCLE_TIME("cycleTime", "Cycle Time"),
    CONTRIBUTION_SCORE("contributionScore", "Contribution Score"),
    PRS_MERGED("prsMerged", "PRs Merged"),
    PRS_OPENED("prsOpened", "PRs Opened"),
    REFACTOR("refactor", "Refactor"),
    HELP("help", "Help"),
    CHURN("churn", "Churn"),
    OTHER("other", "Other"),
    EDIT("edit", "Edit"),
    NET("net", "Net");

    private final String key;
    private final String label;
}
