package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Work type metriklerini commit verisinden hesaplar (runtime).
 * Temel kriter: churnThresholdDays (örn. 21 gün). 21 gün içinde: kendi
 * kodu=CHURN, başkası=HELP_OTHERS.
 * 21 gün dışında: yeni satır=NEW_WORK, mevcut satır=REFACTOR. Bkz.
 * docs/WORK_TYPE_CLASSIFICATION.md
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class CommitMetricsCalculator {

    /**
     * Calculates work type metrics for a commit using effective settings.
     *
     * @param commit   the commit to analyze
     * @param settings effective analysis settings (contains churnThresholdDays)
     * @return calculated metrics
     */
    public GitWorkTypeMetrics calculate(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        if (CollectionUtils.isEmpty(commit.getFileChanges())) {
            log.debug("Commit {} has no file changes; returning zero metrics", commit.shortSha());
            return GitWorkTypeMetrics.builder()
                    .linesAdded(0).linesDeleted(0).linesEdited(0)
                    .newLines(0).churnLines(0).refactorLines(0).helpOthersLines(0)
                    .build();
        }
        String authorEmail = Objects.nonNull(commit.getAuthor()) ? commit.getAuthor().email() : "";
        int churnThreshold = settings.churnThresholdDays();

        int newLines = 0;
        int deletedLines = 0;
        int modifiedLines = 0;
        int churnLines = 0;
        int refactorLines = 0;
        int helpOthersLines = 0;

        for (var file : commit.getFileChanges()) {
            if (Objects.isNull(file.getChangedLines()))
                continue;
            for (ChangedLine line : file.getChangedLines()) {
                switch (line.type()) {
                    case NEW -> newLines++;
                    case DELETED -> deletedLines++;
                    case MODIFIED -> {
                        modifiedLines++;
                        Long days = line.daysSincePreviousModification();

                        if (Objects.nonNull(days) && days <= churnThreshold) {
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

        if (CollectionUtils.isNotEmpty(commit.getFileChanges())) {
            log.debug(
                    "Metrics for commit {}: fileCount={}, new={}, deleted={}, modified={}, churn={}, help={}, refactor={}",
                    commit.shortSha(), commit.getFileChanges().size(),
                    newLines, deletedLines, modifiedLines, churnLines, helpOthersLines, refactorLines);
            if (modifiedLines > 0 && refactorLines == 0) {
                log.debug("Commit {}: modified={} but refactor=0 (all within churn threshold {} days or help others)",
                        commit.shortSha(), modifiedLines, churnThreshold);
            }
        } else {
            log.warn("Metrics: Commit {} has NO file changes (blame may have been skipped; refactor/churn will be 0)",
                    commit.shortSha());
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
            if (max == 0)
                // No measurable line changes (binary-only, blame-skipped, or fully
                // excluded commit) — must NOT be reported as NEW_WORK, or bottleneck
                // aggregation silently misclassifies "no data" as real new-work volume.
                return "NO_DATA";
            if (newLines == max)
                return "NEW_WORK";
            if (churnLines == max)
                return "CHURN";
            if (refactorLines == max)
                return "REFACTOR";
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
