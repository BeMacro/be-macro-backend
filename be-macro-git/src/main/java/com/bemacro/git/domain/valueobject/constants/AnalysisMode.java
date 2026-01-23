package com.bemacro.git.domain.valueobject.constants;

/**
 * Defines how multiple repositories are grouped into analyses.
 * 
 * Used when selectionMode is ALL_ACCESSIBLE or FILTER_BY_ORG
 * to determine whether to create a single combined analysis 
 * or separate analyses for each repository/organization.
 *
 * @author Omer Karabas
 */
public enum AnalysisMode {

    /**
     * All repositories are analyzed together in a single DevelopmentAnalysis.
     * Metrics are aggregated across all repositories.
     * 
     * Result: 1 analysis card in dashboard
     */
    COMBINED,

    /**
     * Each repository or organization gets its own DevelopmentAnalysis.
     * Metrics are calculated per-entity for detailed comparison.
     * 
     * Result: N analysis cards in dashboard (based on branchingType)
     */
    SEPARATE
}
