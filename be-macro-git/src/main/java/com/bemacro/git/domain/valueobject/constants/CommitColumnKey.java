package com.bemacro.git.domain.valueobject.constants;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommitColumnKey implements ColumnKey {
    ID("id", "ID"),
    SHORT_SHA("shortSha", "SHA"),
    MESSAGE("message", "Message"),
    AUTHOR("author", "Author"),
    DATE("authorDate", "Date"),
    FILES("files", "Files"),
    ADDITIONS("additions", "Additions"),
    DELETIONS("deletions", "Deletions"),
    IMPACT_SCORE("impactScore", "Impact Score"),
    WORK_TYPE("workType", "Work Type"),
    REFACTOR("refactor", "Refactor"),
    HELP("help", "Help"),
    CHURN("churn", "Churn"),
    OTHER("other", "Other"),
    NET("net", "Net"),
    SHA("sha", "SHA"),
    FILES_CHANGED("filesChanged", "Files"),
    WEB_URL("webUrl", "URL");

    private final String key;
    private final String label;
}
