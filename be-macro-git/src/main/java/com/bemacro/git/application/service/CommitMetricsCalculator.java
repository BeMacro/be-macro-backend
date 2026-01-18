package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service for calculating work type metrics from raw commit data.
 * All calculations are done at runtime - no pre-computed values stored.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitMetricsCalculator {

    private final JGitConfiguration config;

    /**
     * Calculates work type metrics for a commit.
     *
     * @param commit the commit to analyze
     * @return calculated metrics
     */
    public GitWorkTypeMetrics calculate(Commit commit) {
        String authorEmail = commit.getAuthor().email();
        int churnThreshold = config.getChurnThresholdDays();
        int legacyThreshold = config.getLegacyThresholdDays();
        
        int newLines = 0;
        int deletedLines = 0;
        int modifiedLines = 0;
        int churnLines = 0;
        int legacyLines = 0;
        int helpOthersLines = 0;
        
        for (var file : commit.getFileChanges()) {
            for (ChangedLine line : file.getChangedLines()) {
                switch (line.type()) {
                    case NEW -> newLines++;
                    case DELETED -> deletedLines++;
                    case MODIFIED -> {
                        modifiedLines++;
                        if (line.isChurn(authorEmail, churnThreshold)) {
                            churnLines++;
                        } else if (line.isLegacy(legacyThreshold)) {
                            legacyLines++;
                        } else if (line.isHelpOthers(authorEmail)) {
                            helpOthersLines++;
                        }
                    }
                }
            }
        }
        
        return GitWorkTypeMetrics.builder()
                .linesAdded(newLines)
                .linesDeleted(deletedLines)
                .linesEdited(modifiedLines)
                .newLines(newLines)
                .churnLines(churnLines)
                .legacyLines(legacyLines)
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
            int legacyLines,
            int helpOthersLines
    ) {
        /**
         * Total lines changed.
         */
        public int totalChanges() {
            return linesAdded + linesDeleted + linesEdited;
        }

        /**
         * Impact score (value creation).
         */
        public int impactScore() {
            return newLines + legacyLines + helpOthersLines;
        }

        /**
         * Churn ratio (self-rework percentage).
         */
        public double churnRatio() {
            int total = totalChanges();
            return total > 0 ? (double) churnLines / total : 0.0;
        }
    }
}
