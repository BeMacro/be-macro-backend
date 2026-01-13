package com.bemacro.datasource.model.enums;

/**
 * History category for filtering history events
 */
public enum HistoryCategory {
    /**
     * Activity events: CRUD operations, sync events
     */
    ACTIVITY,

    /**
     * Connection events: connection tests
     */
    CONNECTION,

    /**
     * All events
     */
    ALL
}
