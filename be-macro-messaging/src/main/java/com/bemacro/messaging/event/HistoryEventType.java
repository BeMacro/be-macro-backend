package com.bemacro.messaging.event;

/**
 * Types of history events that can be recorded for datasources.
 */
public enum HistoryEventType {
    CONNECTION_TEST,
    COMMIT_SYNC,
    PULL_REQUEST_SYNC
}
