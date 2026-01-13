package com.bemacro.datasource.model.dto.response;

import lombok.Builder;
import lombok.Value;

/**
 * Stats response for datasource dashboard cards
 * - Total Runs (24h)
 * - Avg Duration
 * - Success Rate
 */
@Value
@Builder
public class DatasourceStatsResponse {
    long totalRuns24h;
    double avgDurationMs;
    double successRate;
    long successCount;
    long failureCount;
}
