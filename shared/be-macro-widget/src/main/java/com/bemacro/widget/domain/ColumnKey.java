package com.bemacro.widget.domain;

import com.bemacro.widget.application.dto.response.TableWidgetData;

/**
 * Interface for column key definitions used in widgets.
 * Provides a contract for accessing column key and label information.
 */
public interface ColumnKey {
    /**
     * Returns the key identifier for the column.
     * @return the column key
     */
    String getKey();

    /**
     * Returns the human-readable label for the column.
     * @return the column label
     */
    String getLabel();

    /**
     * Converts the column key to a ColumnDef object.
     * @return the ColumnDef
     */
    default TableWidgetData.ColumnDef toColumnDef() {
        return TableWidgetData.ColumnDef.builder()
                .key(getKey())
                .dataIndex(getKey())
                .title(getLabel())
                .sorter(true)
                .build();
    }
}
