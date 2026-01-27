package com.bemacro.git.application.service.widget.constants;

import com.bemacro.widget.domain.ColumnKey;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Constants for chart data fields.
 */
@Getter
@RequiredArgsConstructor
public enum ChartDataField implements ColumnKey {
    VALUE("value", "Value"),
    TYPE("type", "Type"),
    DATE("date", "Date"),
    SHA("sha", "SHA"),
    AUTHOR("author", "Author");

    private final String key;
    private final String label;
}
