package com.bemacro.git.application.service.metrics;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Calculator for work type metrics from commit data.
 * Determines work type for each changed line based on blame analysis.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkTypeCalculator {

    /**
     * Calculates complete computed metrics for a commit.
     */
    public ComputedCommitMetrics calculateForCommit(Commit commit, EffectiveAnalysisSettings settings, String configHash) {
        WorkTypeBreakdown breakdown = calculateWorkTypeBreakdown(commit, settings);
        double contributionScore = calculateContributionScore(breakdown, settings);
        
        int totalAdditions = commit.totalNewLines();
        int totalDeletions = commit.totalDeletedLines();
        int filesChanged = commit.fileCount();
        
        return ComputedCommitMetrics.builder()
                .workTypeBreakdown(breakdown)
                .contributionScore(contributionScore)
                .totalAdditions(totalAdditions)
                .totalDeletions(totalDeletions)
                .filesChanged(filesChanged)
                .configHash(configHash)
                .calculatedAt(Instant.now())
                .build();
    }

    /**
     * Calculates work type breakdown from commit file changes.
     */
    public WorkTypeBreakdown calculateWorkTypeBreakdown(Commit commit, EffectiveAnalysisSettings settings) {
        String authorEmail = commit.getAuthor().email();
        int churnThreshold = settings.churnThresholdDays();
        
        int newWorkLines = 0;
        int refactorLines = 0;
        int churnLines = 0;
        int helpOthersLines = 0;
        int deletedLines = 0;
        
        for (FileChange file : commit.getFileChanges()) {
            for (ChangedLine line : file.getChangedLines()) {
                WorkTypeBreakdown.WorkType workType = determineWorkType(
                        line, authorEmail, commit.getAuthorDate(), churnThreshold
                );
                
                switch (workType) {
                    case NEW_WORK -> newWorkLines++;
                    case REFACTOR -> refactorLines++;
                    case CHURN -> churnLines++;
                    case HELP_OTHERS -> helpOthersLines++;
                }
                
                if (line.type() == ChangeLineType.DELETED) {
                    deletedLines++;
                }
            }
        }
        
        return WorkTypeBreakdown.builder()
                .newWorkLines(newWorkLines)
                .refactorLines(refactorLines)
                .churnLines(churnLines)
                .helpOthersLines(helpOthersLines)
                .deletedLines(deletedLines)
                .build();
    }

    /**
     * Determines work type for a single changed line.
     */
    public WorkTypeBreakdown.WorkType determineWorkType(
            ChangedLine line,
            String currentAuthorEmail,
            Instant currentCommitDate,
            int churnThresholdDays
    ) {
        // NEW line - no previous state
        if (line.type() == ChangeLineType.NEW || line.previousState() == null) {
            return WorkTypeBreakdown.WorkType.NEW_WORK;
        }
        
        // DELETED line - treat as refactor (removing old code)
        if (line.type() == ChangeLineType.DELETED) {
            return WorkTypeBreakdown.WorkType.REFACTOR;
        }
        
        // MODIFIED line - check timing and authorship
        long daysSinceLastChange = Duration.between(
                line.previousState().commitDate(),
                currentCommitDate
        ).toDays();
        
        boolean sameAuthor = line.previousState().authorEmail()
                .equalsIgnoreCase(currentAuthorEmail);
        boolean withinThreshold = daysSinceLastChange <= churnThresholdDays;
        
        if (!withinThreshold) {
            // Old code (beyond threshold) → REFACTOR
            return WorkTypeBreakdown.WorkType.REFACTOR;
        } else if (sameAuthor) {
            // Same author, recent code → CHURN
            return WorkTypeBreakdown.WorkType.CHURN;
        } else {
            // Different author, recent code → HELP_OTHERS
            return WorkTypeBreakdown.WorkType.HELP_OTHERS;
        }
    }

    /**
     * Calculates contribution score from work type breakdown.
     */
    public double calculateContributionScore(WorkTypeBreakdown breakdown, EffectiveAnalysisSettings settings) {
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
             + (breakdown.refactorLines() * settings.refactorMultiplier())
             + (breakdown.churnLines() * settings.churnMultiplier())
             + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }
}
