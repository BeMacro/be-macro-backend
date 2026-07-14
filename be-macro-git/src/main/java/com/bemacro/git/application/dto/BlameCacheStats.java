package com.bemacro.git.application.dto;

/**
 * Snapshot of session-scoped blame cache statistics, for diagnostics logging.
 *
 * @param hits   number of cached blame results served without re-running blame
 * @param misses number of blame lookups that had to run
 * @param size   number of entries currently held in the cache
 */
public record BlameCacheStats(int hits, int misses, int size) {
}