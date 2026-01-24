package com.bemacro.git.application.service.metrics;

import com.bemacro.git.application.service.metrics.dto.OverviewMetricsDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for caching aggregated metrics.
 * Uses in-memory ConcurrentHashMap for now.
 * Can be migrated to Redis when Redis dependency is added.
 * 
 * Uses evict-based strategy - no TTL, cache is invalidated on:
 * - Sync completion
 * - Config change
 * - Manual invalidation
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
public class MetricCacheService {

    private static final String OVERVIEW_PREFIX = "overview:";
    
    private final Map<String, OverviewMetricsDto> overviewCache = new ConcurrentHashMap<>();

    /**
     * Gets cached overview metrics.
     */
    public Optional<OverviewMetricsDto> getOverviewMetrics(
            UUID analysisId, LocalDate startDate, LocalDate endDate) {
        
        String key = buildOverviewKey(analysisId, startDate, endDate);
        OverviewMetricsDto cached = overviewCache.get(key);
        
        if (cached != null) {
            log.debug("Cache hit for overview metrics: {}", key);
            return Optional.of(cached);
        }
        
        log.debug("Cache miss for overview metrics: {}", key);
        return Optional.empty();
    }

    /**
     * Caches overview metrics.
     */
    public void cacheOverviewMetrics(
            UUID analysisId, LocalDate startDate, LocalDate endDate, 
            OverviewMetricsDto metrics) {
        
        String key = buildOverviewKey(analysisId, startDate, endDate);
        overviewCache.put(key, metrics);
        log.debug("Cached overview metrics: {}", key);
    }

    /**
     * Evicts all cached metrics for an analysis.
     * Called after sync completion or config change.
     */
    public void evictForAnalysis(UUID analysisId) {
        String prefix = analysisId.toString();
        int evicted = 0;
        
        var iterator = overviewCache.keySet().iterator();
        while (iterator.hasNext()) {
            String key = iterator.next();
            if (key.contains(prefix)) {
                iterator.remove();
                evicted++;
            }
        }
        
        if (evicted > 0) {
            log.info("Evicted {} cache entries for analysis: {}", evicted, analysisId);
        }
    }

    /**
     * Evicts overview metrics for an analysis within a date range.
     */
    public void evictOverviewMetrics(UUID analysisId, LocalDate startDate, LocalDate endDate) {
        String key = buildOverviewKey(analysisId, startDate, endDate);
        overviewCache.remove(key);
        log.debug("Evicted overview cache: {}", key);
    }

    /**
     * Evicts all overview metrics for an analysis (all date ranges).
     */
    public void evictAllOverviewMetrics(UUID analysisId) {
        evictForAnalysis(analysisId);
    }

    /**
     * Checks if cache exists for an analysis.
     */
    public boolean hasCacheForAnalysis(UUID analysisId) {
        String prefix = analysisId.toString();
        return overviewCache.keySet().stream()
                .anyMatch(key -> key.contains(prefix));
    }

    /**
     * Clears all cache entries.
     */
    public void clearAll() {
        int size = overviewCache.size();
        overviewCache.clear();
        log.info("Cleared all cache entries: {}", size);
    }

    // ============ Private Methods ============

    private String buildOverviewKey(UUID analysisId, LocalDate startDate, LocalDate endDate) {
        return analysisId + ":" + OVERVIEW_PREFIX + startDate + "_" + endDate;
    }
}
