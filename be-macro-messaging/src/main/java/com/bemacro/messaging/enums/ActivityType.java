package com.bemacro.messaging.enums;

/**
 * Defines strictly external operations for activity logging.
 * These types represent egress calls to external systems.
 */
public enum ActivityType {
    FETCH_PULL_REQUESTS,
    FETCH_COMMITS,
    FETCH_REVIEWS,
    TEST_CONNECTION,
    WEBHOOK_RECEIVED
}
