package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.LineBlameState;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import com.bemacro.git.domain.valueobject.constants.WorkType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Commit metriklerinin (work type, churn, refactor, help others) doğru hesaplandığını doğrular.
 * Analiz adımındaki (Analysis step) churn threshold ve sınıflandırma kuralları tek kaynaktır:
 * - Churn: X gün içinde (threshold) kendi kodumu değiştiriyorum → aynı author, days <= threshold
 * - Help Others: X gün içinde başkasının kodunu değiştiriyorum → farklı author, days <= threshold
 * - Refactor: Threshold'tan eski kod (kimin yazdığı fark etmez) → days > threshold
 */
class CommitMetricsCalculatorTest {

    private CommitMetricsCalculator calculator;
    /** Analiz adımında seçilen varsayılan churn eşiği (gün) */
    private static final int CHURN_THRESHOLD_DAYS = 21;
    private static final String AUTHOR = "dev@example.com";
    private static final String OTHER_AUTHOR = "other@example.com";

    @BeforeEach
    void setUp() {
        calculator = new CommitMetricsCalculator();
    }

    private static DevelopmentAnalysisSettingsSnapshot settings(int churnThresholdDays) {
        return DevelopmentAnalysisSettingsSnapshot.builder()
                .churnThresholdDays(churnThresholdDays)
                .newWorkMultiplier(1.0)
                .refactorMultiplier(0.8)
                .churnMultiplier(0.7)
                .helpOthersMultiplier(1.1)
                .additionMultiplier(1.0)
                .deletionMultiplier(0.5)
                .smallPrLines(50)
                .mediumPrMaxLines(200)
                .largePrLines(400)
                .firstReviewTargetHours(4)
                .mergeTimeTargetHours(24)
                .includeDraftPrs(false)
                .includeClosedPrs(true)
                .excludedExtensions("")
                .excludedPaths("")
                .maxFileSizeKb(1024)
                .maxLinesPerFile(10000)
                .excludeMergeCommits(true)
                .excludeBotCommits(true)
                .botPatterns("")
                .schedulerEnabled(true)
                .fetchIntervalMinutes(15)
                .reanalysisIntervalHours(24)
                .initialSyncDays(730)
                .inactiveThresholdDays(30)
                .maxRetries(3)
                .retryDelayMs(60000L)
                .maxCommitsPerRun(5000)
                .batchSize(100)
                .build();
    }

    private static Commit commit(String authorEmail, List<FileChange> fileChanges) {
        return Commit.builder()
                .id(CommitSha.of("abc1234567890abcdef1234567890abcdef12"))
                .author(new Contributor("Dev", authorEmail))
                .fileChanges(fileChanges)
                .build();
    }

    @Nested
    @DisplayName("Line type counts")
    class LineTypeCounts {

        @Test
        @DisplayName("New line → newLines=1, others 0")
        void newLineOnly() {
            Instant now = Instant.now();
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("code", AUTHOR, "sha1", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(1, m.newLines());
            assertEquals(0, m.linesDeleted());
            assertEquals(0, m.linesEdited());
            assertEquals(0, m.churnLines());
            assertEquals(0, m.refactorLines());
            assertEquals(0, m.helpOthersLines());
        }

        @Test
        @DisplayName("Deleted line → linesDeleted=1")
        void deletedLineOnly() {
            Instant now = Instant.now();
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.DELETED)
                    .previousState(new LineBlameState("old", AUTHOR, "sha1", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(0, m.newLines());
            assertEquals(1, m.linesDeleted());
            assertEquals(0, m.linesEdited());
        }

        @Test
        @DisplayName("Modified line, same author, 50 days ago → refactor=1, churn=0")
        void modifiedSameAuthorBeyondThresholdIsRefactor() {
            Instant now = Instant.now();
            Instant fiftyDaysAgo = now.minusSeconds(50L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "prev", fiftyDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(0, m.newLines());
            assertEquals(0, m.linesDeleted());
            assertEquals(1, m.linesEdited());
            assertEquals(0, m.churnLines());
            assertEquals(1, m.refactorLines());
            assertEquals(0, m.helpOthersLines());
        }

        @Test
        @DisplayName("Modified line, same author, 10 days ago → churn=1, refactor=0")
        void modifiedSameAuthorWithinThresholdIsChurn() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "prev", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(1, m.churnLines());
            assertEquals(0, m.refactorLines());
            assertEquals(0, m.helpOthersLines());
        }

        @Test
        @DisplayName("Modified line, different author, 10 days ago → helpOthers=1")
        void modifiedDifferentAuthorWithinThresholdIsHelpOthers() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", OTHER_AUTHOR, "prev", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(0, m.churnLines());
            assertEquals(0, m.refactorLines());
            assertEquals(1, m.helpOthersLines());
        }

        @Test
        @DisplayName("Boundary: exactly 21 days → churn (within threshold)")
        void boundaryExactlyThresholdDaysIsChurn() {
            Instant now = Instant.now();
            Instant twentyOneDaysAgo = now.minusSeconds(21L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "prev", twentyOneDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(21));

            assertEquals(1, m.churnLines());
            assertEquals(0, m.refactorLines());
        }

        @Test
        @DisplayName("Boundary: 22 days → refactor (beyond threshold)")
        void boundaryOneDayBeyondThresholdIsRefactor() {
            Instant now = Instant.now();
            Instant twentyTwoDaysAgo = now.minusSeconds(22L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "prev", twentyTwoDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(21));

            assertEquals(0, m.churnLines());
            assertEquals(1, m.refactorLines());
        }
    }

    /**
     * Analiz adımındaki (Analysis step) churn threshold tek kaynaktır.
     * Aynı satır, farklı threshold → farklı sınıf (churn / refactor / help others).
     */
    @Nested
    @DisplayName("Analysis step: churn threshold tek kaynak")
    class AnalysisStepChurnThreshold {

        @Test
        @DisplayName("21 gün içinde kendi kodumu değiştiriyorum → CHURN (same author, within threshold)")
        void withinThresholdSameAuthorIsChurn() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            // Önceki commit benim (AUTHOR), şimdi yine ben değiştiriyorum → churn
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("eski", AUTHOR, "prevSha", tenDaysAgo))
                    .currentState(new LineBlameState("yeni", AUTHOR, "currSha", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(21));

            assertEquals(1, m.churnLines(), "21 gün içinde kendi kodum → churn");
            assertEquals(0, m.helpOthersLines());
            assertEquals(0, m.refactorLines());
        }

        @Test
        @DisplayName("21 gün içinde başkasının kodunu değiştiriyorum → HELP OTHERS (different author, within threshold)")
        void withinThresholdDifferentAuthorIsHelpOthers() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            // Önceki commit başkası (OTHER_AUTHOR), ben değiştiriyorum → help others
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("eski", OTHER_AUTHOR, "prevSha", tenDaysAgo))
                    .currentState(new LineBlameState("yeni", AUTHOR, "currSha", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(21));

            assertEquals(1, m.helpOthersLines(), "21 gün içinde başkasının kodu → help others");
            assertEquals(0, m.churnLines());
            assertEquals(0, m.refactorLines());
        }

        @Test
        @DisplayName("21 günden eski kod (kim yazdıysa) → REFACTOR (beyond threshold)")
        void beyondThresholdIsRefactorRegardlessOfAuthor() {
            Instant now = Instant.now();
            Instant fiftyDaysAgo = now.minusSeconds(50L * 24 * 3600);
            ChangedLine sameAuthor = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("a", AUTHOR, "p1", fiftyDaysAgo))
                    .currentState(new LineBlameState("b", AUTHOR, "c1", now))
                    .build();
            ChangedLine otherAuthor = ChangedLine.builder()
                    .lineNumber(2)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("x", OTHER_AUTHOR, "p2", fiftyDaysAgo))
                    .currentState(new LineBlameState("y", AUTHOR, "c2", now))
                    .build();
            FileChange fc = FileChange.builder()
                    .filePath("a.java")
                    .changedLines(List.of(sameAuthor, otherAuthor))
                    .build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(21));

            assertEquals(2, m.refactorLines(), "21 günden eski tüm değişiklikler → refactor");
            assertEquals(0, m.churnLines());
            assertEquals(0, m.helpOthersLines());
        }

        @Test
        @DisplayName("Threshold 7 gün: 10 gün önceki değişiklik → refactor (analysis step değeri kullanılır)")
        void thresholdFromSettingsUsed_10DaysWithThreshold7IsRefactor() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "p", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "c", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(7));

            assertEquals(0, m.churnLines());
            assertEquals(1, m.refactorLines(), "Threshold 7 iken 10 gün > 7 → refactor");
        }

        @Test
        @DisplayName("Threshold 30 gün: 10 gün önceki kendi kodum → churn (analysis step değeri kullanılır)")
        void thresholdFromSettingsUsed_10DaysWithThreshold30IsChurn() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "p", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "c", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(30));

            assertEquals(1, m.churnLines(), "Threshold 30 iken 10 gün <= 30, aynı author → churn");
            assertEquals(0, m.refactorLines());
        }

        @Test
        @DisplayName("Threshold 30 gün: 10 gün önceki başkasının kodu → help others")
        void threshold30_DifferentAuthor10DaysAgo_IsHelpOthers() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine line = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", OTHER_AUTHOR, "p", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "c", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("a.java").changedLines(List.of(line)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var m = calculator.calculate(c, settings(30));

            assertEquals(1, m.helpOthersLines());
            assertEquals(0, m.churnLines());
            assertEquals(0, m.refactorLines());
        }
    }

    @Nested
    @DisplayName("Mixed commit (integration-style)")
    class MixedCommit {

        @Test
        @DisplayName("1 new, 1 deleted, 1 refactor (50d), 2 churn (10d), 1 help others → correct counts")
        void testCalculateMetricsMixed() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            Instant fiftyDaysAgo = now.minusSeconds(50L * 24 * 3600);

            ChangedLine newLine = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("code", AUTHOR, "sha1", now))
                    .build();
            ChangedLine deletedLine = ChangedLine.builder()
                    .lineNumber(2)
                    .type(ChangeLineType.DELETED)
                    .previousState(new LineBlameState("code", AUTHOR, "sha1", now))
                    .build();
            ChangedLine refactorLine = ChangedLine.builder()
                    .lineNumber(3)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("code", AUTHOR, "prev", fiftyDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();
            ChangedLine churn1 = ChangedLine.builder()
                    .lineNumber(4)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("a", AUTHOR, "p1", tenDaysAgo))
                    .currentState(new LineBlameState("b", AUTHOR, "c1", now))
                    .build();
            ChangedLine churn2 = ChangedLine.builder()
                    .lineNumber(5)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("x", AUTHOR, "p2", tenDaysAgo))
                    .currentState(new LineBlameState("y", AUTHOR, "c2", now))
                    .build();
            ChangedLine helpOthers = ChangedLine.builder()
                    .lineNumber(6)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", OTHER_AUTHOR, "prev", tenDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "curr", now))
                    .build();

            List<ChangedLine> lines = List.of(newLine, deletedLine, refactorLine, churn1, churn2, helpOthers);
            FileChange fileChange = FileChange.builder()
                    .filePath("test.java")
                    .changedLines(lines)
                    .build();
            Commit commit = commit(AUTHOR, List.of(fileChange));
            var settings = settings(CHURN_THRESHOLD_DAYS);

            var metrics = calculator.calculate(commit, settings);

            assertEquals(1, metrics.newLines());
            assertEquals(1, metrics.linesDeleted());
            assertEquals(4, metrics.linesEdited());
            assertEquals(2, metrics.churnLines());
            assertEquals(1, metrics.refactorLines());
            assertEquals(1, metrics.helpOthersLines());
        }
    }

    @Nested
    @DisplayName("WorkTypeBreakdown and derived metrics")
    class WorkTypeBreakdownAndDerived {

        @Test
        @DisplayName("toWorkTypeBreakdown matches counts and dominant = CHURN when churn max")
        void toWorkTypeBreakdownAndDominantChurn() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine c1 = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("a", AUTHOR, "p", tenDaysAgo))
                    .currentState(new LineBlameState("b", AUTHOR, "c", now))
                    .build();
            ChangedLine c2 = ChangedLine.builder()
                    .lineNumber(2)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("x", AUTHOR, "p2", tenDaysAgo))
                    .currentState(new LineBlameState("y", AUTHOR, "c2", now))
                    .build();
            FileChange fc = FileChange.builder().filePath("f.java").changedLines(List.of(c1, c2)).build();
            Commit c = commit(AUTHOR, List.of(fc));

            var metrics = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));
            var breakdown = metrics.toWorkTypeBreakdown();

            assertNotNull(breakdown);
            assertEquals(2, breakdown.churnLines());
            assertEquals(0, breakdown.newWorkLines());
            assertEquals(0, breakdown.refactorLines());
            assertEquals(0, breakdown.helpOthersLines());
            assertEquals(WorkType.CHURN, breakdown.dominantWorkType());
        }

        @Test
        @DisplayName("impactScore = new + refactor + helpOthers (churn excluded)")
        void impactScoreExcludesChurn() {
            Instant now = Instant.now();
            Instant fiftyDaysAgo = now.minusSeconds(50L * 24 * 3600);
            ChangedLine newLine = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("x", AUTHOR, "s", now))
                    .build();
            ChangedLine churnLine = ChangedLine.builder()
                    .lineNumber(2)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("a", AUTHOR, "p", now.minusSeconds(5L * 24 * 3600)))
                    .currentState(new LineBlameState("b", AUTHOR, "c", now))
                    .build();
            ChangedLine refactorLine = ChangedLine.builder()
                    .lineNumber(3)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("old", AUTHOR, "p", fiftyDaysAgo))
                    .currentState(new LineBlameState("new", AUTHOR, "c", now))
                    .build();
            FileChange fc = FileChange.builder()
                    .filePath("f.java")
                    .changedLines(List.of(newLine, churnLine, refactorLine))
                    .build();
            Commit commit = commit(AUTHOR, List.of(fc));

            var metrics = calculator.calculate(commit, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(1, metrics.newLines());
            assertEquals(1, metrics.churnLines());
            assertEquals(1, metrics.refactorLines());
            // impactScore = new + refactor + helpOthers (churn excluded)
            assertEquals(1 + 1, metrics.impactScore());
        }

        @Test
        @DisplayName("churnRatio = churnLines / totalChanges")
        void churnRatio() {
            Instant now = Instant.now();
            Instant tenDaysAgo = now.minusSeconds(10L * 24 * 3600);
            ChangedLine newLine = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("x", AUTHOR, "s", now))
                    .build();
            ChangedLine churnLine = ChangedLine.builder()
                    .lineNumber(2)
                    .type(ChangeLineType.MODIFIED)
                    .previousState(new LineBlameState("a", AUTHOR, "p", tenDaysAgo))
                    .currentState(new LineBlameState("b", AUTHOR, "c", now))
                    .build();
            FileChange fc = FileChange.builder()
                    .filePath("f.java")
                    .changedLines(List.of(newLine, churnLine))
                    .build();
            Commit commit = commit(AUTHOR, List.of(fc));

            var metrics = calculator.calculate(commit, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(2, metrics.totalChanges());
            assertEquals(1, metrics.churnLines());
            assertEquals(0.5, metrics.churnRatio());
        }
    }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("Commit with no file changes → all zeros")
        void emptyFileChanges() {
            Commit c = commit(AUTHOR, List.of());
            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(0, m.newLines());
            assertEquals(0, m.linesDeleted());
            assertEquals(0, m.linesEdited());
            assertEquals(0, m.churnLines());
            assertEquals(0, m.refactorLines());
            assertEquals(0, m.helpOthersLines());
            assertEquals(0, m.totalChanges());
        }

        @Test
        @DisplayName("Multiple files: counts aggregate across files")
        void multipleFilesAggregate() {
            Instant now = Instant.now();
            ChangedLine n1 = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("a", AUTHOR, "s", now))
                    .build();
            ChangedLine n2 = ChangedLine.builder()
                    .lineNumber(1)
                    .type(ChangeLineType.NEW)
                    .currentState(new LineBlameState("b", AUTHOR, "s2", now))
                    .build();
            FileChange f1 = FileChange.builder().filePath("a.java").changedLines(List.of(n1)).build();
            FileChange f2 = FileChange.builder().filePath("b.java").changedLines(List.of(n2)).build();
            Commit c = commit(AUTHOR, List.of(f1, f2));

            var m = calculator.calculate(c, settings(CHURN_THRESHOLD_DAYS));

            assertEquals(2, m.newLines());
        }
    }
}
