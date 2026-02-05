package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.FileChurnMetricsRepository;
import com.bemacro.git.domain.entity.FileChurnMetrics;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Service for detecting PR-level flags (Quick Fix, Merge Conflict, Hotspot).
 * Called during PR sync from GitHub/GitLab API.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrFlagDetectionService {

    private final FileChurnMetricsRepository fileChurnMetricsRepository;

    /**
     * Calculate PR-level flags (Quick Fix, Merge Conflict, Hotspot).
     * Called during PR sync from GitHub/GitLab API.
     *
     * @param pr        The pull request to analyze
     * @param mergeable Whether the PR is mergeable (from Git API)
     * @param mergeState The mergeable state from Git API (clean, dirty, unstable, unknown)
     * @param settings  Effective analysis settings
     */
    public void detectPrFlags(
            PullRequest pr,
            Boolean mergeable,
            String mergeState,
            EffectiveAnalysisSettings settings
    ) {
        // 1. Quick Fix Pattern Detection
        if (settings.quickFixDetectionEnabled() && pr.getTitle() != null) {
            detectQuickFixPattern(pr, settings);
        }

        // 2. Merge Conflict Detection (from Git API)
        if (settings.conflictDetectionEnabled()) {
            detectMergeConflicts(pr, mergeable, mergeState);
        }

        // 3. Hotspot Detection (from file_churn_metrics)
        if (settings.hotspotMinChangeCount() > 0) {
            detectHotspotFiles(pr, settings);
        }

        log.debug("Detected flags for PR {}: quickFix={}, conflicts={}, hotspotFiles={}",
                pr.getId(), pr.getIsQuickFix(), pr.getHasMergeConflicts(), pr.getHotspotFileCount());
    }

    /**
     * Quick Fix Pattern Detection.
     * Matches regex patterns against PR title.
     */
    private void detectQuickFixPattern(PullRequest pr, EffectiveAnalysisSettings settings) {
        String patternsCsv = settings.quickFixPatterns();
        if (patternsCsv == null || patternsCsv.isBlank()) {
            pr.setIsQuickFix(false);
            return;
        }

        boolean isQuickFix = detectQuickFixPattern(pr.getTitle(), patternsCsv);
        pr.setIsQuickFix(isQuickFix);

        if (isQuickFix) {
            String matchedPattern = findMatchedPattern(pr.getTitle(), patternsCsv);
            pr.setQuickFixPatternMatched(matchedPattern);
            log.info("Quick fix pattern matched for PR {}: {}", pr.getId(), matchedPattern);
        } else {
            pr.setQuickFixPatternMatched(null);
        }
    }

    /**
     * Quick Fix Pattern Detection.
     * Matches regex patterns against PR title.
     */
    private boolean detectQuickFixPattern(String title, String patternsCsv) {
        if (title == null || patternsCsv == null) {
            return false;
        }

        String[] patterns = patternsCsv.split(",");
        String titleLower = title.toLowerCase();

        for (String pattern : patterns) {
            try {
                Pattern regex = Pattern.compile(pattern.trim(), Pattern.CASE_INSENSITIVE);
                if (regex.matcher(title).find()) {
                    return true;
                }
            } catch (PatternSyntaxException e) {
                // Invalid regex, try literal match
                if (titleLower.contains(pattern.trim().toLowerCase())) {
                    return true;
                }
            }
        }

        return false;
    }

    private String findMatchedPattern(String title, String patternsCsv) {
        String[] patterns = patternsCsv.split(",");
        String titleLower = title.toLowerCase();

        for (String pattern : patterns) {
            String trimmed = pattern.trim();
            if (titleLower.contains(trimmed.toLowerCase())) {
                return trimmed;
            }
        }

        return null;
    }

    /**
     * Merge Conflict Detection (from Git API).
     */
    private void detectMergeConflicts(PullRequest pr, Boolean mergeable, String mergeState) {
        // "dirty" state means conflicts exist
        boolean hasConflicts = !Boolean.TRUE.equals(mergeable) && "dirty".equals(mergeState);

        pr.setHasMergeConflicts(hasConflicts);
        pr.setMergeableState(mergeState);
        pr.setConflictsCheckedAt(Instant.now());

        if (hasConflicts) {
            log.warn("Merge conflicts detected for PR {}", pr.getId());
        }
    }

    /**
     * Hotspot File Detection.
     * Checks if PR files are high-churn (from file_churn_metrics table).
     */
    private void detectHotspotFiles(PullRequest pr, EffectiveAnalysisSettings settings) {
        List<String> hotspots = new ArrayList<>();

        // Get commit SHAs from PR
        if (pr.getCommitShas() == null || pr.getCommitShas().isEmpty()) {
            log.debug("No commits in PR {}, skipping hotspot detection", pr.getId());
            pr.setHotspotFileCount(0);
            pr.setHotspotFiles(hotspots);
            return;
        }

        // We would need to get files changed in PR commits
        // For now, this is a placeholder that would need actual file change tracking
        // This would typically come from the PR's file changes or commit file changes

        // Placeholder: In real implementation, you would:
        // 1. Get all files changed in PR commits
        // 2. Check each file against file_churn_metrics
        // 3. Add files that meet the threshold criteria

        int thresholdDays = settings.hotspotThresholdDays();
        int minChangeCount = settings.hotspotMinChangeCount();

        Instant cutoff = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(thresholdDays));

        // Example for one file (would iterate through all PR files in real implementation):
        // FileChurnMetrics churn = fileChurnMetricsRepository
        //     .findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
        //         pr.getDevelopmentAnalysisId(),
        //         filePath,
        //         cutoff
        //     );
        //
        // if (churn != null && churn.getChangeCount() >= minChangeCount) {
        //     hotspots.add(filePath);
        // }

        pr.setHotspotFileCount(hotspots.size());
        pr.setHotspotFiles(hotspots);

        if (!hotspots.isEmpty()) {
            log.info("Detected {} hotspot files for PR {}", hotspots.size(), pr.getId());
        }
    }

    /**
     * Check if a specific file is a hotspot.
     * Can be called when iterating through PR files.
     */
    public boolean isFileHotspot(
            UUID analysisId,
            String filePath,
            int thresholdDays,
            int minChangeCount
    ) {
        Instant cutoff = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(thresholdDays));

        FileChurnMetrics churn = fileChurnMetricsRepository
                .findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
                        analysisId,
                        filePath,
                        cutoff
                );

        return churn != null && churn.getChangeCount() >= minChangeCount;
    }
}
