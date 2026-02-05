package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.FileChurnMetrics;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for FileChurnMetrics entity.
 *
 * @author Ömer Karabaş
 */
public interface FileChurnMetricsRepository {

    /**
     * Save file churn metrics.
     */
    FileChurnMetrics save(FileChurnMetrics metrics);

    /**
     * Save multiple file churn metrics.
     */
    List<FileChurnMetrics> saveAll(List<FileChurnMetrics> metrics);

    /**
     * Find by ID.
     */
    Optional<FileChurnMetrics> findById(UUID id);

    /**
     * Find latest file churn metrics for a specific file in analysis.
     * Returns the most recent metrics with periodEnd after the cutoff.
     */
    Optional<FileChurnMetrics> findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath,
            Instant cutoff
    );

    /**
     * Find all file churn metrics for an analysis in a period.
     */
    List<FileChurnMetrics> findByAnalysisIdAndPeriodEndBetween(
            UUID analysisId,
            Instant periodStart,
            Instant periodEnd
    );

    /**
     * Find all file churn metrics for a specific file.
     */
    List<FileChurnMetrics> findByAnalysisIdAndFilePathOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath
    );

    /**
     * Find high-risk files (changeCount >= threshold) in analysis.
     */
    List<FileChurnMetrics> findByAnalysisIdAndChangeCountGreaterThanEqualOrderByChangeCountDesc(
            UUID analysisId,
            int minChangeCount
    );

    /**
     * Find all metrics for an analysis.
     */
    List<FileChurnMetrics> findByAnalysisId(UUID analysisId);

    /**
     * Delete by ID.
     */
    void deleteById(UUID id);

    /**
     * Delete all metrics for an analysis.
     */
    void deleteByAnalysisId(UUID analysisId);

    /**
     * Delete metrics older than cutoff date.
     */
    void deleteByPeriodEndBefore(Instant cutoff);
}
