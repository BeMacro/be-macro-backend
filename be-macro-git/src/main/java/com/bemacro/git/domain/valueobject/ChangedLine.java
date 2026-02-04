package com.bemacro.git.domain.valueobject;

import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import lombok.Builder;

import java.time.Duration;

/**
 * ChangedLine represents a single line that was changed in a commit.
 * Contains both the previous state (before the change) and current state (after
 * the change).
 *
 * Provides line-by-line blame information showing what the line was before and
 * what it is now.
 *
 * Line Types:
 * - New Line: previousState = null, currentState != null
 * - Modified Line: both states != null, content differs
 * - Deleted Line: previousState != null, currentState = null
 *
 * Used for detailed blame analysis and work type calculations.
 *
 * @param lineNumber    the line number in the file (1-based)
 * @param previousState the state of the line before this commit (null for new
 *                      lines)
 * @param currentState  the state of the line after this commit (null for
 *                      deleted lines)
 * @param type          the type of line change (NEW, DELETED, MODIFIED)
 *
 * @author Ömer Karabaş
 */
@Builder
public record ChangedLine(
        int lineNumber,
        LineBlameState previousState,
        LineBlameState currentState,
        ChangeLineType type) {
    /**
     * Compact constructor with validation and type determination.
     */
    public ChangedLine {
        if (lineNumber < 1) {
            throw new IllegalArgumentException("Line number must be >= 1");
        }
        if (previousState == null && currentState == null) {
            throw new IllegalArgumentException("At least one state (previous or current) must be non-null");
        }

        // Auto-determine type if not provided
        if (type == null) {
            type = determineType(previousState, currentState);
        }
    }

    /**
     * Determines line type based on states.
     */
    private static ChangeLineType determineType(LineBlameState previous, LineBlameState current) {
        if (previous == null)
            return ChangeLineType.NEW;
        if (current == null)
            return ChangeLineType.DELETED;
        return ChangeLineType.MODIFIED;
    }

    /**
     * Calculates days since previous modification.
     * Returns null if this is not a modified line.
     */
    public Long daysSincePreviousModification() {
        if (type != ChangeLineType.MODIFIED || previousState == null || currentState == null) {
            return null;
        }

        return Duration.between(
                previousState.commitDate(),
                currentState.commitDate()).toDays();
    }

    /**
     * Checks if this line represents churn (same author, within threshold days).
     *
     * @param currentAuthorEmail the author of the current commit
     * @param churnThresholdDays the threshold in days to consider as churn
     * @return true if this is a churn line
     */
    public boolean isChurn(String currentAuthorEmail, int churnThresholdDays) {
        if (type != ChangeLineType.MODIFIED || previousState == null) {
            return false;
        }
        if (previousState.authorEmail().equalsIgnoreCase(currentAuthorEmail)) {
            Long days = daysSincePreviousModification();
            return days != null && days <= churnThresholdDays;
        }
        return false;
    }

    /**
     * Checks if this line modifies legacy code (older than threshold days).
     *
     * @param legacyThresholdDays the threshold in days to consider as legacy
     * @return true if this is a legacy modification
     */
    public boolean isLegacy(int legacyThresholdDays) {
        if (type != ChangeLineType.MODIFIED) {
            return false;
        }
        Long days = daysSincePreviousModification();
        return days != null && days >= legacyThresholdDays;
    }

    /**
     * Checks if this line modifies someone else's recent code.
     * Help Others = Different author AND within threshold days.
     * If older than threshold, it's considered Refactor instead.
     *
     * @param currentAuthorEmail the author of the current commit
     * @param thresholdDays      the threshold in days to consider as "recent"
     * @return true if this is helping others (different author, within threshold)
     */
    public boolean isHelpOthers(String currentAuthorEmail, int thresholdDays) {
        if (type != ChangeLineType.MODIFIED || previousState == null) {
            return false;
        }
        Long days = daysSincePreviousModification();
        return days != null
                && days <= thresholdDays // Must be within threshold
                && !previousState.authorEmail().equalsIgnoreCase(currentAuthorEmail);
    }
}
