package com.bemacro.git.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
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
public class JGitConfiguration {

    // ==========================================
    // CLONE CONFIGURATION
    // ==========================================

    /**
     * Base directory for cloning repositories.
     * Default: ${java.io.tmpdir}/git-repositories
     */
    private String baseClonePath = System.getProperty("java.io.tmpdir") + "/git-repositories";

    /**
     * Connection timeout in seconds.
     * Default: 60 seconds
     */
    private int connectionTimeoutSeconds = 60;

    /**
     * Clone timeout in seconds.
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
     * Default: 16
     */
    private int parallelThreads = 16;

    /**
     * Batch size for progressive commit processing.
     * Default: 100 commits per batch
     */
    private int batchSize = 100;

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
}
