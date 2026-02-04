package com.bemacro.git.domain.valueobject.metrics;

import com.bemacro.git.domain.valueobject.constants.WorkType;
import lombok.Builder;

/**
 * Value object representing the breakdown of work types in a commit.
 * 
 * Work Types:
 * - NEW_WORK: Completely new lines added
 * - REFACTOR: Modifying old code (beyond churn threshold)
 * - CHURN: Same author modifying their own recent code (within churn threshold)
 * - HELP_OTHERS: Modifying someone else's recent code (within churn threshold)
 *
 * @author Ömer Karabaş
 */
@lombok.Data
@lombok.AllArgsConstructor
@lombok.NoArgsConstructor
@lombok.experimental.Accessors(fluent = true)
@com.fasterxml.jackson.annotation.JsonAutoDetect(fieldVisibility = com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.ANY)
@Builder
public class WorkTypeBreakdown {
    private int newWorkLines;
    private int refactorLines;
    private int churnLines;
    private int helpOthersLines;
    private int deletedLines;

    /**
     * Creates an empty breakdown with all zeros.
     */
    public static WorkTypeBreakdown empty() {
        return new WorkTypeBreakdown(0, 0, 0, 0, 0);
    }

    /**
     * Total lines changed (excluding deleted).
     */
    public int totalActiveLines() {
        return newWorkLines + refactorLines + churnLines + helpOthersLines;
    }

    /**
     * Total lines including deleted.
     */
    public int totalLines() {
        return totalActiveLines() + deletedLines;
    }

    /**
     * New work percentage.
     */
    public double newWorkPercentage() {
        int total = totalActiveLines();
        return total > 0 ? (newWorkLines * 100.0) / total : 0.0;
    }

    /**
     * Refactor percentage.
     */
    public double refactorPercentage() {
        int total = totalActiveLines();
        return total > 0 ? (refactorLines * 100.0) / total : 0.0;
    }

    /**
     * Churn percentage.
     */
    public double churnPercentage() {
        int total = totalActiveLines();
        return total > 0 ? (churnLines * 100.0) / total : 0.0;
    }

    /**
     * Help others percentage.
     */
    public double helpOthersPercentage() {
        int total = totalActiveLines();
        return total > 0 ? (helpOthersLines * 100.0) / total : 0.0;
    }

    /**
     * Returns the dominant work type.
     */
    public WorkType dominantWorkType() {
        int max = Math.max(Math.max(newWorkLines, refactorLines),
                Math.max(churnLines, helpOthersLines));

        if (max == 0)
            return WorkType.NEW_WORK;
        if (max == newWorkLines)
            return WorkType.NEW_WORK;
        if (max == refactorLines)
            return WorkType.REFACTOR;
        if (max == churnLines)
            return WorkType.CHURN;
        return WorkType.HELP_OTHERS;
    }

    /**
     * Adds another breakdown to this one.
     */
    public WorkTypeBreakdown add(WorkTypeBreakdown other) {
        return WorkTypeBreakdown.builder()
                .newWorkLines(this.newWorkLines + other.newWorkLines)
                .refactorLines(this.refactorLines + other.refactorLines)
                .churnLines(this.churnLines + other.churnLines)
                .helpOthersLines(this.helpOthersLines + other.helpOthersLines)
                .deletedLines(this.deletedLines + other.deletedLines)
                .build();
    }
}
