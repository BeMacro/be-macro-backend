package com.bemacro.common.port;

import java.time.Instant;
import java.util.UUID;

/**
 * Port for triggering git analysis operations.
 * Defined in common module to avoid circular dependency between git and
 * datasource.
 *
 * @author Ömer Karabaş
 */
public interface GitAnalysisPort {

    /**
     * Triggers commit collection for a datasource.
     */
    GitAnalysisResult collectCommits(GitAnalysisRequest request);

    /**
     * Request for git analysis.
     */
    record GitAnalysisRequest(
            UUID datasourceId,
            String repositoryUrl,
            String authToken,
            Instant startDate,
            Instant endDate) {
    }

    /**
     * Result of git analysis.
     */
    record GitAnalysisResult(
            UUID datasourceId,
            int commitsCollected,
            int filesAnalyzed,
            long durationMs,
            String status,
            String errorMessage) {
        public static GitAnalysisResult success(UUID datasourceId, int commits, int files, long duration) {
            return new GitAnalysisResult(datasourceId, commits, files, duration, "SUCCESS", null);
        }

        public static GitAnalysisResult failure(UUID datasourceId, long duration, String error) {
            return new GitAnalysisResult(datasourceId, 0, 0, duration, "FAILED", error);
        }
    }
}
