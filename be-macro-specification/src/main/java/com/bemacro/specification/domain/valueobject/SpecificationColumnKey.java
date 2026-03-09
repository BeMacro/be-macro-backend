package com.bemacro.specification.domain.valueobject;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SpecificationColumnKey implements ColumnKey {
    KEY("key", "Key"),
    TITLE("title", "Title"),
    TYPE("type", "Type"),
    STATE("state", "State"),
    PHASE("phase", "Phase"),
    ASSIGNEE("assignee", "Assignee"),
    STORY_POINTS("storyPoints", "SP"),
    CREATED_AT("createdAt", "Created"),
    UPDATED_AT("updatedAt", "Updated"),
    CYCLE_TIME("cycleTimeDays", "Cycle Time"),
    LEAD_TIME("leadTimeDays", "Lead Time"),
    PRIORITY("priority", "Priority");

    private final String key;
    private final String label;
}
