package com.bemacro.widget.design;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Semantic colors for charts and visualizations.
 * Each color has a purpose and should be used consistently.
 */
@Getter
@RequiredArgsConstructor
public enum SemanticColor {

    // Primary chart colors
    PRIMARY("#3B82F6", "Blue - Primary data series"),
    SECONDARY("#8B5CF6", "Violet - Secondary data series"),
    TERTIARY("#EC4899", "Pink - Third data series"),
    QUATERNARY("#F59E0B", "Amber - Fourth data series"),

    // Status colors
    SUCCESS("#22C55E", "Green - Positive outcomes"),
    WARNING("#F59E0B", "Amber - Caution"),
    ERROR("#EF4444", "Red - Negative outcomes"),
    INFO("#3B82F6", "Blue - Informational"),
    NEUTRAL("#6B7280", "Gray - Neutral/disabled"),

    // Cycle time phases
    PHASE_PICKUP("#3B82F6", "Blue - Pickup/wait time"),
    PHASE_REVIEW("#8B5CF6", "Violet - Review time"),
    PHASE_MERGE("#10B981", "Emerald - Merge time"),

    // PR sizes
    SIZE_SMALL("#22C55E", "Green - Small PR (ideal)"),
    SIZE_MEDIUM("#3B82F6", "Blue - Medium PR"),
    SIZE_LARGE("#F59E0B", "Amber - Large PR"),
    SIZE_XLARGE("#EF4444", "Red - Extra large PR"),

    // Collaboration
    COLLAB_MUTUAL("#22C55E", "Green - Mutual collaboration"),
    COLLAB_ONEWAY("#3B82F6", "Blue - One-way collaboration"),
    COLLAB_CROSSTEAM("#8B5CF6", "Violet - Cross-team"),
    COLLAB_SAMETEAM("#3B82F6", "Blue - Same team"),

    // Knowledge distribution
    KNOWLEDGE_HEALTHY("#22C55E", "Green - Healthy distribution"),
    KNOWLEDGE_ISLAND("#EF4444", "Red - Knowledge island"),
    KNOWLEDGE_LOW_OWNERSHIP("#F59E0B", "Amber - Low ownership"),
    KNOWLEDGE_ORPHANED("#6B7280", "Gray - Orphaned file"),

    // Trend arrows
    TREND_POSITIVE("#22C55E", "Green - Positive trend"),
    TREND_NEGATIVE("#EF4444", "Red - Negative trend"),
    TREND_STABLE("#6B7280", "Gray - Stable/no change"),

    // Rank badges
    RANK_GOLD("#F59E0B", "Amber - First place"),
    RANK_SILVER("#9CA3AF", "Gray - Second place"),
    RANK_BRONZE("#D97706", "Orange - Third place"),

    // Background
    BG_DEFAULT("#FFFFFF", "White - Default background"),
    BG_MUTED("#F9FAFB", "Light gray - Muted background"),
    BG_DARK("#1F2937", "Dark - Tooltip background");

    private final String hex;
    private final String description;

    /**
     * Get color with opacity (for fills, backgrounds).
     * @param opacity 0.0 to 1.0
     */
    public String withOpacity(double opacity) {
        int r = Integer.parseInt(hex.substring(1, 3), 16);
        int g = Integer.parseInt(hex.substring(3, 5), 16);
        int b = Integer.parseInt(hex.substring(5, 7), 16);
        return String.format("rgba(%d, %d, %d, %.2f)", r, g, b, opacity);
    }
}
