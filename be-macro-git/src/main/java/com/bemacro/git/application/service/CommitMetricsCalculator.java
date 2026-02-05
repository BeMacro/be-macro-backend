package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service for calculating work type metrics from raw commit data.
 * All calculations are done at runtime - no pre-computed values stored.
 * 
 * Work Type Classification (aligned with Pluralsight Flow):
 * - NEW_WORK: Completely new lines added
 * - CHURN: Same author modifying their own recent code (within threshold)
 * - HELP_OTHERS: Different author modifying someone's recent code (within
 * threshold)
 * - REFACTOR: Any modification to code older than threshold (regardless of
 * author)
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
public class CommitMetricsCalculator {

    /**
     * Calculates work type metrics for a commit using effective settings.
     *
     * @param commit   the commit to analyze
     * @param settings effective analysis settings (contains churnThresholdDays)
     * @return calculated metrics
     */
    public GitWorkTypeMetrics calculate(Commit commit, EffectiveAnalysisSettings settings) {
        String authorEmail = commit.getAuthor().email();
        int churnThreshold = settings.churnThresholdDays();

        int newLines = 0;
        int deletedLines = 0;
        int modifiedLines = 0;
        int churnLines = 0;
        int refactorLines = 0;
        int helpOthersLines = 0;

        for (var file : commit.getFileChanges()) {
            for (ChangedLine line : file.getChangedLines()) {
                switch (line.type()) {
                    case NEW -> newLines++;
                    case DELETED -> deletedLines++;
                    case MODIFIED -> {
                        modifiedLines++;
                        Long days = line.daysSincePreviousModification();

                        if (days != null && days <= churnThreshold) {
                            // Within threshold - check author
                            if (line.isChurn(authorEmail, churnThreshold)) {
                                churnLines++; // Same author = Churn
                            } else {
                                helpOthersLines++; // Different author = Help Others
                            }
                        } else {
                            // Beyond threshold = Refactor (regardless of author)
                            refactorLines++;
                        }
                    }
                }
            }
        }

        if (commit.getFileChanges() != null && !commit.getFileChanges().isEmpty()) {
            log.debug(
                    "Metrics for commit {}: fileCount={}, new={}, deleted={}, modified={}, churn={}, help={}, refactor={}",
                    commit.shortSha(), commit.getFileChanges().size(),
                    newLines, deletedLines, modifiedLines, churnLines, helpOthersLines, refactorLines);
        } else {
            log.warn("Metrics: Commit {} has NO file changes", commit.shortSha());
        }

        return GitWorkTypeMetrics.builder()
                .linesAdded(newLines)
                .linesDeleted(deletedLines)
                .linesEdited(modifiedLines)
                .newLines(newLines)
                .churnLines(churnLines)
                .refactorLines(refactorLines)
                .helpOthersLines(helpOthersLines)
                .build();
    }

    /**
     * Work type metrics record.
     */
    @Builder
    public record GitWorkTypeMetrics(
            int linesAdded,
            int linesDeleted,
            int linesEdited,
            int newLines,
            int churnLines,
            int refactorLines,
            int helpOthersLines) {
        /**
         * Total lines changed.
         */
        public int totalChanges() {
            return linesAdded + linesDeleted + linesEdited;
        }

        /**
         * Impact score (value creation).
         * Churn is excluded as it represents rework, not new value.
         */
        public int impactScore() {
            return newLines + refactorLines + helpOthersLines;
        }

        /**
         * Churn ratio (self-rework percentage).
         */
        public double churnRatio() {
            int total = totalChanges();
            return total > 0 ? (double) churnLines / total : 0.0;
        }

        /**
         * Dominant work type by line count (NEW_WORK, CHURN, REFACTOR, HELP_OTHERS).
         */
        public String dominantWorkType() {
            int max = Math.max(Math.max(newLines, churnLines), Math.max(refactorLines, helpOthersLines));
            if (max == 0) return "NEW_WORK";
            if (newLines == max) return "NEW_WORK";
            if (churnLines == max) return "CHURN";
            if (refactorLines == max) return "REFACTOR";
            return "HELP_OTHERS";
        }

        public com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown toWorkTypeBreakdown() {
            return com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown.builder()
                    .newWorkLines(newLines)
                    .refactorLines(refactorLines)
                    .churnLines(churnLines)
                    .helpOthersLines(helpOthersLines)
                    .deletedLines(linesDeleted)
                    .build();
        }
    }
}
