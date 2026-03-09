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
    MERGED_AT("mergedAt", "Merged At"),
    TIME_TO_MERGE("timeToMerge", "Time to Merge (h)"),
    REVIEW_ROUNDS("reviewRounds", "Rounds"),
    COMMITS("commits", "Commits"),
    SIZE("size", "Size"),
    SCORE("score", "Score"),
    WEB_URL("webUrl", "URL");

    private final String key;
    private final String label;
}
