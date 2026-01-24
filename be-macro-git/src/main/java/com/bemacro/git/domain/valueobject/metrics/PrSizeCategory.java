package com.bemacro.git.domain.valueobject.metrics;

/**
 * PR size category based on lines changed.
 * 
 * Categories based on industry research:
 * - SMALL: < 50 lines - 87% defect detection, 45 min review
 * - MEDIUM: 50-200 lines - 78% defect detection, 1.5h review
 * - LARGE: 200-400 lines - 65% defect detection, 2.8h review
 * - XLARGE: > 400 lines - 42% defect detection, 4.2h review
 *
 * @author Ömer Karabaş
 */
public enum PrSizeCategory {
    SMALL(0, 50, "Small"),
    MEDIUM(50, 200, "Medium"),
    LARGE(200, 400, "Large"),
    XLARGE(400, Integer.MAX_VALUE, "Extra Large");

    private final int minLines;
    private final int maxLines;
    private final String displayName;

    PrSizeCategory(int minLines, int maxLines, String displayName) {
        this.minLines = minLines;
        this.maxLines = maxLines;
        this.displayName = displayName;
    }

    public int getMinLines() {
        return minLines;
    }

    public int getMaxLines() {
        return maxLines;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Determines category from total lines changed.
     */
    public static PrSizeCategory fromLines(int totalLines) {
        if (totalLines < 50) return SMALL;
        if (totalLines < 200) return MEDIUM;
        if (totalLines < 400) return LARGE;
        return XLARGE;
    }

    /**
     * Determines category from additions and deletions.
     */
    public static PrSizeCategory fromAdditionsAndDeletions(int additions, int deletions) {
        return fromLines(additions + deletions);
    }

    /**
     * Checks if this size is considered "oversized" (potentially problematic).
     */
    public boolean isOversized() {
        return this == LARGE || this == XLARGE;
    }

    /**
     * Returns expected defect detection rate based on research.
     */
    public int expectedDefectDetectionRate() {
        return switch (this) {
            case SMALL -> 87;
            case MEDIUM -> 78;
            case LARGE -> 65;
            case XLARGE -> 42;
        };
    }

    /**
     * Returns expected review time in minutes based on research.
     */
    public int expectedReviewMinutes() {
        return switch (this) {
            case SMALL -> 45;
            case MEDIUM -> 90;
            case LARGE -> 168;
            case XLARGE -> 252;
        };
    }
}
