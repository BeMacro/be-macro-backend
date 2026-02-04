package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.LineBlameState;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommitMetricsCalculatorTest {

        @Test
        void testCalculateMetrics() {
                // Setup
                CommitMetricsCalculator calculator = new CommitMetricsCalculator();

                // Create effective settings with test thresholds using builder
                EffectiveAnalysisSettings settings = EffectiveAnalysisSettings.builder()
                                .churnThresholdDays(21)
                                .newWorkMultiplier(1.0)
                                .refactorMultiplier(0.8)
                                .churnMultiplier(0.5)
                                .helpOthersMultiplier(0.7)
                                .additionMultiplier(1.0)
                                .deletionMultiplier(0.5)
                                .smallPrLines(200)
                                .mediumPrMaxLines(500)
                                .largePrLines(1000)
                                .firstReviewTargetHours(24)
                                .mergeTimeTargetHours(48)
                                .includeDraftPrs(false)
                                .includeClosedPrs(false)
                                .excludedExtensions("")
                                .excludedPaths("")
                                .maxFileSizeKb(500)
                                .maxLinesPerFile(10000)
                                .excludeMergeCommits(true)
                                .excludeBotCommits(true)
                                .botPatterns("")
                                .schedulerEnabled(true)
                                .fetchIntervalMinutes(60)
                                .reanalysisIntervalHours(24)
                                .initialSyncDays(90)
                                .inactiveThresholdDays(30)
                                .maxRetries(3)
                                .retryDelayMs(1000L)
                                .maxCommitsPerRun(1000)
                                .batchSize(100)
                                .build();

                // Create sample data matching DB structure
                String author = "test@example.com";
                Instant recent = Instant.now();

                // 1. New Line
                ChangedLine newLine = ChangedLine.builder()
                                .lineNumber(1)
                                .type(ChangeLineType.NEW)
                                .currentState(new LineBlameState("code", author, "sha1", recent))
                                .build();

                // 2. Deleted Line
                ChangedLine deletedLine = ChangedLine.builder()
                                .lineNumber(2)
                                .type(ChangeLineType.DELETED)
                                .previousState(new LineBlameState("code", author, "sha1", recent))
                                .build();

                // 3. Modified Line (refactor - 50 days old, beyond churn threshold of 21 days)
                ChangedLine normalEdit = ChangedLine.builder()
                                .lineNumber(3)
                                .type(ChangeLineType.MODIFIED)
                                .previousState(new LineBlameState("code", author, "prev",
                                                recent.minusSeconds(60 * 60 * 24 * 50)))
                                .currentState(new LineBlameState("new", author, "curr", recent))
                                .build();

                List<ChangedLine> lines = List.of(newLine, deletedLine, normalEdit);

                FileChange fileChange = FileChange.builder()
                                .filePath("test.java")
                                .changedLines(lines)
                                .build();

                Commit commit = Commit.builder()
                                .id(com.bemacro.git.domain.valueobject.CommitSha
                                                .of("abc1234567890abcdef1234567890abcdef12"))
                                .author(new Contributor("Test", author))
                                .fileChanges(List.of(fileChange))
                                .build();

                // Execute
                CommitMetricsCalculator.GitWorkTypeMetrics metrics = calculator.calculate(commit, settings);

                // Verify
                System.out.println("Metrics: " + metrics);

                assertEquals(1, metrics.newLines(), "Should have 1 new line");
                assertEquals(1, metrics.linesDeleted(), "Should have 1 deleted line");
                assertEquals(1, metrics.linesEdited(), "Should have 1 edited line");
        }
}
