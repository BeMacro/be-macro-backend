package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.CommitRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.FileChurnMetricsRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.FileChurnMetrics;
import com.bemacro.git.domain.entity.FileChange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for calculating and managing file churn metrics.
 * Tracks file-level change patterns for hotspot detection.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileChurnMetricsService {

    private final FileChurnMetricsRepository repository;
    private final CommitRepository commitRepository;
    private final DevelopmentAnalysisRepository analysisRepository;

    /**
     * Get latest file churn metrics for a file in analysis period.
     */
    public FileChurnMetrics getLatestFileChurn(
            UUID analysisId,
            String filePath,
            int periodDays
    ) {
        Instant cutoff = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(periodDays));

        return repository
                .findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
                        analysisId,
                        filePath,
                        cutoff
                )
                .orElse(null);
    }

    /**
     * Calculate file churn metrics for a specific analysis.
     * Should be called periodically (e.g., daily).
     */
    @Scheduled(cron = "0 0 2 * * ?") // 2 AM daily
    @Transactional
    public void calculateFileChurnMetrics() {
        log.info("Starting scheduled file churn metrics calculation");

        // Get all active analyses
        List<DevelopmentAnalysis> analyses = analysisRepository.findAllActive();

        log.info("Found {} active analyses for churn calculation", analyses.size());

        for (DevelopmentAnalysis analysis : analyses) {
            try {
                calculateFileChurnForAnalysis(analysis.getId());
            } catch (Exception e) {
                log.error("Error calculating churn for analysis {}", analysis.getId(), e);
            }
        }

        log.info("Completed scheduled file churn metrics calculation");
    }

    /**
     * Calculate file churn metrics for a specific analysis.
     */
    @Transactional
    public void calculateFileChurnForAnalysis(UUID analysisId) {
        log.debug("Calculating file churn metrics for analysis {}", analysisId);

        Instant periodStart = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(30));
        Instant periodEnd = Instant.now();

        // Group commits by file
        Map<String, FileChurnAccumulator> accumulators = new HashMap<>();

        List<Commit> commits = commitRepository.findByAnalysisIdAndAuthorDateAfter(analysisId, periodStart);

        log.debug("Found {} commits in period for analysis {}", commits.size(), analysisId);

        for (Commit commit : commits) {
            List<FileChange> files = commit.getFileChanges();
            if (files == null || files.isEmpty()) {
                continue;
            }

            String authorEmail = commit.getAuthor() != null ? commit.getAuthor().email() : "unknown";

            for (FileChange file : files) {
                String filePath = file.getFilePath();
                int linesChanged = file.totalChanges();

                accumulators
                        .computeIfAbsent(filePath, k -> new FileChurnAccumulator())
                        .addCommit(authorEmail, linesChanged);
            }
        }

        // Save metrics
        int savedCount = 0;
        for (Map.Entry<String, FileChurnAccumulator> entry : accumulators.entrySet()) {
            FileChurnAccumulator acc = entry.getValue();

            String riskLevel = determineRiskLevel(acc.getChangeCount());

            FileChurnMetrics metrics = FileChurnMetrics.builder()
                    .analysisId(analysisId)
                    .filePath(entry.getKey())
                    .periodStart(periodStart)
                    .periodEnd(periodEnd)
                    .changeCount(acc.getChangeCount())
                    .uniqueAuthors(acc.getUniqueAuthors())
                    .linesChanged(acc.getLinesChanged())
                    .riskLevel(riskLevel)
                    .createdAt(Instant.now())
                    .build();

            repository.save(metrics);
            savedCount++;

            if (log.isTraceEnabled()) {
                log.trace("Saved churn metrics for file {}: {} changes, {} authors, risk={}",
                        entry.getKey(), acc.getChangeCount(), acc.getUniqueAuthors().size(), riskLevel);
            }
        }

        log.info("Calculated and saved {} file churn metrics for analysis {}", savedCount, analysisId);

        // Cleanup old metrics (older than 90 days)
        cleanupOldMetrics(analysisId);
    }

    /**
     * Get hotspot files for an analysis.
     */
    public List<FileChurnMetrics> getHotspotFiles(
            UUID analysisId,
            int thresholdDays,
            int minChangeCount
    ) {
        Instant cutoff = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(thresholdDays));

        return repository.findByAnalysisIdAndPeriodEndBetween(analysisId, cutoff, Instant.now())
                .stream()
                .filter(m -> m.getChangeCount() >= minChangeCount)
                .sorted(Comparator.comparingInt(FileChurnMetrics::getChangeCount).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Get all metrics for an analysis.
     */
    public List<FileChurnMetrics> getMetricsForAnalysis(UUID analysisId) {
        return repository.findByAnalysisId(analysisId);
    }

    /**
     * Get metrics for a specific file.
     */
    public List<FileChurnMetrics> getMetricsForFile(UUID analysisId, String filePath) {
        return repository.findByAnalysisIdAndFilePathOrderByPeriodEndDesc(analysisId, filePath);
    }

    /**
     * Delete old metrics to save space.
     */
    @Transactional
    public void cleanupOldMetrics(UUID analysisId) {
        Instant cutoff = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(90));

        long deletedCount = repository.findByAnalysisIdAndPeriodEndBetween(analysisId, Instant.EPOCH, cutoff)
                .stream()
                .peek(m -> repository.deleteById(m.getId()))
                .count();

        if (deletedCount > 0) {
            log.info("Cleaned up {} old file churn metrics for analysis {}", deletedCount, analysisId);
        }
    }

    private String determineRiskLevel(int changeCount) {
        if (changeCount >= 10) return "HIGH";
        if (changeCount >= 5) return "MEDIUM";
        return "LOW";
    }

    /**
     * Accumulator for calculating file churn metrics.
     */
    private static class FileChurnAccumulator {
        private final Set<String> authors = new HashSet<>();
        private int changeCount = 0;
        private int linesChanged = 0;

        public void addCommit(String authorEmail, int lines) {
            authors.add(authorEmail);
            changeCount++;
            linesChanged += lines;
        }

        public int getChangeCount() {
            return changeCount;
        }

        public List<String> getUniqueAuthors() {
            return new ArrayList<>(authors);
        }

        public int getLinesChanged() {
            return linesChanged;
        }
    }
}
