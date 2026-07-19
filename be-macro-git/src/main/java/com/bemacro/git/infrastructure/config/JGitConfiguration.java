package com.bemacro.git.infrastructure.config;

import com.bemacro.git.application.dto.GitAnalysisProperties;
import com.bemacro.git.application.port.output.GitAnalysisConfigPort;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * JGit configuration properties.
 * 
 * Configures JGit behavior including clone settings, parallel processing, 
 * and work type analysis thresholds.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "jgit")
public class JGitConfiguration implements GitAnalysisConfigPort {

    // ==========================================
    // CLONE CONFIGURATION
    // ==========================================

    /**
     * Base directory for cloning repositories.
     * Default: ${java.io.tmpdir}/git-repositories
     */
    private String baseClonePath = System.getProperty("java.io.tmpdir") + "/git-repositories";

    /**
     * Clone timeout in seconds. Applied to {@code CloneCommand.setTimeout()} —
     * JGit's {@code TransportCommand} exposes a single overall transport timeout,
     * there is no distinct connect-vs-read split at this API level.
     * Default: 300 seconds (5 minutes)
     */
    private int cloneTimeoutSeconds = 300;

    /**
     * Whether to delete cloned repositories after analysis.
     * Default: true (cleanup enabled)
     */
    private boolean cleanupAfterAnalysis = true;

    /**
     * Skip working tree checkout during clone.
     * Improves clone performance significantly for analysis-only use cases.
     * Default: true (optimization enabled)
     */
    private boolean noCheckout = true;

    // ==========================================
    // ANALYSIS CONFIGURATION
    // ==========================================

    /**
     * Number of parallel threads for commit analysis.
     * Reserved for Faz C (bounded parallel commit analysis) — not yet wired.
     * Default: 16
     */
    private int parallelThreads = 16;

    /**
     * Churn threshold in days.
     * Lines modified within this threshold by the same author are considered churn.
     * Default: 21 days
     */
    private int churnThresholdDays = 21;

    /**
     * Legacy threshold in days.
     * Code older than this threshold is considered "legacy".
     * Default: 90 days
     */
    private int legacyThresholdDays = 90;

    /**
     * Maximum file size in MB for blame analysis.
     * Files larger than this will be skipped.
     * Default: 10 MB
     */
    private int maxFileSizeMB = 10;

    /**
     * Maximum number of BlameResult entries cached per commit collection run.
     * The cache is session-scoped (created and discarded per run) and bounded
     * to prevent unbounded memory growth. When full, new blame results still
     * execute but are not cached.
     * Default: 10000
     */
    private int maxBlameCacheEntries = 10000;

    /**
     * Commit-level failure ratio (0.0-1.0) above which a commit collection run is
     * marked FAILED instead of publishing a false success signal. Below this ratio,
     * the run still succeeds but failures are visible via WARN logs and counters.
     * Default: 0.10 (10%)
     */
    private double analysisFailureRatioThreshold = 0.10;

    @Override
    public GitAnalysisProperties getProperties() {
        return new GitAnalysisProperties(analysisFailureRatioThreshold);
    }
}
