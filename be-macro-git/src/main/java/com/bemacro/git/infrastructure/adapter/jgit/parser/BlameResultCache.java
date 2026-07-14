package com.bemacro.git.infrastructure.adapter.jgit.parser;

import org.eclipse.jgit.blame.BlameResult;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Session-scoped cache for BlameResult objects, keyed by commitSha:filePath.
 * Lives for one commit collection run, then discarded. Bounded by maxEntries
 * to prevent unbounded memory growth; when full, skips caching new entries
 * (the blame still executes, just isn't cached).
 */
public class BlameResultCache {

    private final ConcurrentMap<String, BlameResult> cache = new ConcurrentHashMap<>();
    private final int maxEntries;
    private int hits;
    private int misses;

    public BlameResultCache(int maxEntries) {
        this.maxEntries = maxEntries;
    }

    private String key(String commitSha, String filePath) {
        return commitSha + ":" + filePath;
    }

    public BlameResult get(String commitSha, String filePath) {
        BlameResult result = cache.get(key(commitSha, filePath));
        if (result != null) {
            hits++;
        } else {
            misses++;
        }
        return result;
    }

    public void put(String commitSha, String filePath, BlameResult result) {
        if (result == null || cache.size() >= maxEntries) {
            return;
        }
        cache.putIfAbsent(key(commitSha, filePath), result);
    }

    public int getHits() {
        return hits;
    }

    public int getMisses() {
        return misses;
    }

    public int size() {
        return cache.size();
    }
}
