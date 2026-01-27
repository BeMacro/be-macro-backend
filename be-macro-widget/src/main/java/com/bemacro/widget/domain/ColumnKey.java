package com.bemacro.widget.domain;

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
}
